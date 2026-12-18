-- =====================================================================
--  LÍA · Base de datos en la nube (PostgreSQL / Supabase)
--  Se corre UNA SOLA VEZ. Es idempotente: si ya existe algo, lo respeta.
--  Qué hace: crea tablas, índices, permisos por fila (RLS), realtime y datos iniciales.
--  Cómo: Supabase > SQL Editor > pega todo > Run.  (o: psql "$DATABASE_URL" -f 001_esquema_y_semilla.sql)
-- =====================================================================
begin;

create extension if not exists pgcrypto;

-- ---------- Tipos ----------
do $$ begin create type app_role      as enum ('walker','companion');                      exception when duplicate_object then null; end $$;
do $$ begin create type link_status   as enum ('pending','active','revoked');              exception when duplicate_object then null; end $$;
do $$ begin create type alert_type    as enum ('obstacle','route','sos','device','info');  exception when duplicate_object then null; end $$;
do $$ begin create type camera_kind   as enum ('rayban','gopro','dji','wifi','phone');     exception when duplicate_object then null; end $$;

-- ---------- Perfiles (1 por usuario de auth) ----------
create table if not exists profiles (
  id           uuid primary key references auth.users(id) on delete cascade,
  display_name text        not null default '',
  role         app_role    not null default 'walker',
  language     text        not null default 'es-MX',
  created_at   timestamptz not null default now()
);

-- ---------- Códigos y vínculos caminante <-> acompañante ----------
create table if not exists pair_codes (
  code        text primary key check (code ~ '^LIA-[0-9]{4}$'),
  walker_id   uuid not null references profiles(id) on delete cascade,
  expires_at  timestamptz not null default now() + interval '24 hours',
  used        boolean not null default false,
  created_at  timestamptz not null default now()
);

create table if not exists links (
  id            uuid primary key default gen_random_uuid(),
  walker_id     uuid not null references profiles(id) on delete cascade,
  companion_id  uuid not null references profiles(id) on delete cascade,
  status        link_status not null default 'active',
  can_see_location boolean not null default true,
  can_see_routes   boolean not null default true,
  can_receive_sos  boolean not null default true,
  can_see_camera   boolean not null default false,   -- versión futura; siempre requiere permiso explícito del caminante
  created_at    timestamptz not null default now(),
  unique (walker_id, companion_id),
  check (walker_id <> companion_id)
);
create index if not exists links_companion_idx on links(companion_id) where status = 'active';

-- ---------- Ubicación en vivo (una fila por caminante, se actualiza) ----------
create table if not exists live_location (
  walker_id   uuid primary key references profiles(id) on delete cascade,
  lat         double precision not null,
  lng         double precision not null,
  speed_kmh   real not null default 0,
  battery     smallint check (battery between 0 and 100),
  status      text not null default 'Detenido',
  destination text,
  glasses_connected boolean not null default false,
  sharing     boolean not null default false,
  updated_at  timestamptz not null default now()
);

-- ---------- Historial de ubicaciones (para "Historial de rutas") ----------
create table if not exists location_history (
  id         bigint generated always as identity primary key,
  walker_id  uuid not null references profiles(id) on delete cascade,
  lat        double precision not null,
  lng        double precision not null,
  at         timestamptz not null default now()
);
create index if not exists location_history_walker_at on location_history(walker_id, at desc);

-- ---------- Rutas ----------
create table if not exists routes (
  id          uuid primary key default gen_random_uuid(),
  walker_id   uuid not null references profiles(id) on delete cascade,
  destination text not null,
  distance_m  integer not null,
  duration_s  integer not null,
  finished    boolean not null default false,
  started_at  timestamptz not null default now()
);
create index if not exists routes_walker_started on routes(walker_id, started_at desc);

-- ---------- Alertas (obstáculos, SOS, rutas) ----------
create table if not exists alerts (
  id         uuid primary key default gen_random_uuid(),
  walker_id  uuid not null references profiles(id) on delete cascade,
  type       alert_type not null,
  title      text not null,
  detail     text,
  lat        double precision,
  lng        double precision,
  false_alarm boolean not null default false,
  created_at timestamptz not null default now()
);
create index if not exists alerts_walker_created on alerts(walker_id, created_at desc);

-- ---------- Lugares guardados ----------
create table if not exists saved_places (
  id         uuid primary key default gen_random_uuid(),
  walker_id  uuid not null references profiles(id) on delete cascade,
  name       text not null,
  lat        double precision not null,
  lng        double precision not null,
  created_at timestamptz not null default now(),
  unique (walker_id, name)
);

-- ---------- Dispositivos del caminante ----------
create table if not exists devices (
  id         uuid primary key default gen_random_uuid(),
  walker_id  uuid not null references profiles(id) on delete cascade,
  kind       camera_kind not null,
  label      text not null,
  last_seen  timestamptz,
  battery    smallint
);

-- ---------- Sesiones de prueba de visión (métricas de Pruebas) ----------
create table if not exists test_sessions (
  id           uuid primary key default gen_random_uuid(),
  walker_id    uuid not null references profiles(id) on delete cascade,
  model        text,
  avg_latency_ms integer,
  avg_fps      real,
  alerts_total integer not null default 0,
  false_alarms integer not null default 0,
  created_at   timestamptz not null default now()
);

-- ---------- Catálogo de objetos que Lía reconoce (RF02 / RF03) ----------
create table if not exists object_catalog (
  kind        text primary key,
  label_es    text not null,
  hazard      boolean not null,
  reference   boolean not null,
  urgent      boolean not null default false,
  real_height_m real not null
);

-- =====================  SEGURIDAD (RLS)  =====================
alter table profiles         enable row level security;
alter table pair_codes       enable row level security;
alter table links            enable row level security;
alter table live_location    enable row level security;
alter table location_history enable row level security;
alter table routes           enable row level security;
alter table alerts           enable row level security;
alter table saved_places     enable row level security;
alter table devices          enable row level security;
alter table test_sessions    enable row level security;
alter table object_catalog   enable row level security;

-- ¿El usuario actual acompaña a este caminante con el permiso indicado?
create or replace function lia_can_see(walker uuid, what text) returns boolean
language sql stable security definer set search_path = public as $$
  select exists (
    select 1 from links l
    where l.walker_id = walker and l.companion_id = auth.uid() and l.status = 'active'
      and case what
            when 'location' then l.can_see_location
            when 'routes'   then l.can_see_routes
            when 'sos'      then l.can_receive_sos
            when 'camera'   then l.can_see_camera
            else false end
  );
$$;

do $$ begin
  -- profiles
  create policy profiles_self   on profiles for all    using (id = auth.uid()) with check (id = auth.uid());
  create policy profiles_linked on profiles for select using (exists (select 1 from links l where l.status='active' and ((l.walker_id = auth.uid() and l.companion_id = profiles.id) or (l.companion_id = auth.uid() and l.walker_id = profiles.id))));
  -- pair_codes: solo el dueño; el canje se hace con la función lia_pair()
  create policy pair_codes_owner on pair_codes for all using (walker_id = auth.uid()) with check (walker_id = auth.uid());
  -- links
  create policy links_parties  on links for select using (walker_id = auth.uid() or companion_id = auth.uid());
  create policy links_walker_edit on links for update using (walker_id = auth.uid()) with check (walker_id = auth.uid());
  create policy links_either_delete on links for delete using (walker_id = auth.uid() or companion_id = auth.uid());
  -- ubicación en vivo: el caminante escribe; el acompañante lee solo si hay permiso
  create policy live_walker_write on live_location for all using (walker_id = auth.uid()) with check (walker_id = auth.uid());
  create policy live_companion_read on live_location for select using (sharing and lia_can_see(walker_id, 'location'));
  create policy hist_walker on location_history for all using (walker_id = auth.uid()) with check (walker_id = auth.uid());
  create policy hist_companion on location_history for select using (lia_can_see(walker_id, 'routes'));
  create policy routes_walker on routes for all using (walker_id = auth.uid()) with check (walker_id = auth.uid());
  create policy routes_companion on routes for select using (lia_can_see(walker_id, 'routes'));
  create policy alerts_walker on alerts for all using (walker_id = auth.uid()) with check (walker_id = auth.uid());
  create policy alerts_companion on alerts for select using (lia_can_see(walker_id, 'sos'));
  create policy places_walker on saved_places for all using (walker_id = auth.uid()) with check (walker_id = auth.uid());
  create policy devices_walker on devices for all using (walker_id = auth.uid()) with check (walker_id = auth.uid());
  create policy tests_walker on test_sessions for all using (walker_id = auth.uid()) with check (walker_id = auth.uid());
  create policy catalog_read on object_catalog for select using (true);
exception when duplicate_object then null; end $$;

-- ---------- Crear perfil automáticamente al registrarse ----------
create or replace function lia_handle_new_user() returns trigger
language plpgsql security definer set search_path = public as $$
begin
  insert into profiles(id, display_name) values (new.id, coalesce(new.raw_user_meta_data->>'name','')) on conflict do nothing;
  return new;
end $$;
drop trigger if exists lia_on_auth_user_created on auth.users;
create trigger lia_on_auth_user_created after insert on auth.users for each row execute function lia_handle_new_user();

-- ---------- Generar código LIA-#### (el caminante) ----------
create or replace function lia_create_pair_code() returns text
language plpgsql security definer set search_path = public as $$
declare c text; tries int := 0;
begin
  if auth.uid() is null then raise exception 'No hay sesión'; end if;
  loop
    c := 'LIA-' || lpad((floor(random()*9000)+1000)::int::text, 4, '0');
    begin
      insert into pair_codes(code, walker_id) values (c, auth.uid());
      return c;
    exception when unique_violation then
      tries := tries + 1; if tries > 20 then raise exception 'No pude generar un código'; end if;
    end;
  end loop;
end $$;

-- ---------- Canjear código (el acompañante) ----------
create or replace function lia_pair(p_code text) returns text
language plpgsql security definer set search_path = public as $$
declare pc pair_codes; wname text;
begin
  if auth.uid() is null then raise exception 'No hay sesión'; end if;
  select * into pc from pair_codes where code = upper(trim(p_code)) and not used and expires_at > now();
  if not found then raise exception 'Código inválido o vencido'; end if;
  if pc.walker_id = auth.uid() then raise exception 'No puedes vincularte contigo mismo'; end if;
  insert into links(walker_id, companion_id) values (pc.walker_id, auth.uid())
    on conflict (walker_id, companion_id) do update set status = 'active';
  update pair_codes set used = true where code = pc.code;
  update profiles set role = 'companion' where id = auth.uid();
  select display_name into wname from profiles where id = pc.walker_id;
  return coalesce(nullif(wname,''), 'tu persona de confianza');
end $$;

-- ---------- Tiempo real ----------
do $$ begin
  alter publication supabase_realtime add table live_location;
exception when duplicate_object then null; when undefined_object then null; end $$;
do $$ begin
  alter publication supabase_realtime add table alerts;
exception when duplicate_object then null; when undefined_object then null; end $$;

-- =====================  DATOS INICIALES  =====================
insert into object_catalog(kind, label_es, hazard, reference, urgent, real_height_m) values
  ('PERSON',      'Persona',             true,  false, false, 1.7),
  ('VEHICLE',     'Vehículo',            true,  false, true,  1.5),
  ('FURNITURE',   'Mueble',              true,  false, false, 0.9),
  ('OBSTACLE',    'Obstáculo',           true,  false, false, 0.8),
  ('ANIMAL',      'Animal',              true,  false, false, 0.6),
  ('STAIRS',      'Escalón o escalera',  true,  true,  true,  0.5),
  ('DOOR',        'Puerta',              false, true,  false, 2.0),
  ('WINDOW',      'Ventana',             false, true,  false, 1.2),
  ('CURB',        'Banqueta',            false, true,  false, 0.2),
  ('STREET_SIGN', 'Señal',               false, true,  false, 0.7)
on conflict (kind) do nothing;

commit;

-- Para datos de demostración (usuarios y alertas de ejemplo) corre aparte: backend/002_demo_opcional.sql
