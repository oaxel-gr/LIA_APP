# ¿Prefieres Firebase en vez de Supabase?
El contrato es el mismo (ver `SharingRepository.kt`). En Firestore:
- `users/{uid}`: perfil. `pairCodes/{code}`: walkerId, expiresAt. `links/{walkerId_companionId}`: permisos.
- `live/{walkerId}`: ubicación (un documento que se actualiza). `alerts/{id}`: subcolección por caminante.
- Reglas: el caminante escribe en `live/{uid}`; el acompañante lee solo si existe `links/{uid_companion}` activo con `canSeeLocation`.
Las tablas SQL de arriba sirven de guía para los campos.
