-- OPCIONAL. Solo para ver la app de Familia con datos mientras pruebas. NO lo corras en producción.
-- Requiere que ya exista al menos un usuario (regístrate en la app primero). Usa el primer perfil como "caminante demo".
do $$
declare w uuid;
begin
  select id into w from profiles order by created_at limit 1;
  if w is null then raise notice 'No hay perfiles aún'; return; end if;
  insert into live_location(walker_id, lat, lng, speed_kmh, battery, status, destination, glasses_connected, sharing)
    values (w, 20.5888, -100.3899, 4, 82, 'Caminando', 'Alameda Hidalgo', true, true)
    on conflict (walker_id) do update set updated_at = now();
  insert into alerts(walker_id, type, title, detail) values
    (w,'obstacle','Obstáculo evitado','Persona al frente, 3 m'),
    (w,'route','Cruzó Av. Zaragoza','Con aviso de Lía'),
    (w,'route','Salió de casa','Ruta a la Alameda'),
    (w,'device','Lentes conectados','Batería 94%');
  insert into saved_places(walker_id, name, lat, lng) values (w,'Casa',20.5931,-100.3922),(w,'Trabajo',20.5870,-100.3880),(w,'Farmacia',20.5900,-100.3905) on conflict do nothing;
end $$;
