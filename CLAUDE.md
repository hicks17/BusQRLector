# Gestión Transporte

Plataforma multiempresa de transporte de personal. `front/` (React + Vite, puerto 5180), `api/` (Express + Socket.IO, puerto 8020), `docs/`.
Arranque completo: `npm run dev` desde la raíz.

## Base de datos

PostgreSQL 16 en el contenedor Docker `transporte-db` (datos en `api/database/.env`).

- Host `localhost`, puerto `5432`, base `transporte`, usuario `transporte`, contraseña `transporte_local`.
- No hay `psql` instalado en la máquina: usa siempre el del contenedor.

```bash
# Consulta puntual
docker exec transporte-db psql -U transporte -d transporte -c "SELECT ..."

# Listar tablas / ver columnas, índices y llaves de una tabla
docker exec transporte-db psql -U transporte -d transporte -c "\dt"
docker exec transporte-db psql -U transporte -d transporte -c "\d viajes"

# Ejecutar un archivo SQL
docker exec -i transporte-db psql -v ON_ERROR_STOP=1 -U transporte -d transporte < api/database/init/NN_tema.sql
```

Si el contenedor no responde: `open -a Docker` y luego `npm --prefix api run db:up`.

### Reglas

- Antes de escribir SQL o código que toque tablas, revisa las columnas reales con `\d <tabla>`; no las adivines.
- Para explorar usa solo `SELECT`. Pide confirmación antes de `INSERT`, `UPDATE`, `DELETE`, `DROP`, `TRUNCATE` o `npm run db:reset` (borra la base y la recrea con data demo).
- Toda consulta de negocio filtra por `empresa_id`. Los estatus y tipos se comparan por `clave`, nunca por `id`.
- Los cambios de esquema van en un archivo nuevo e idempotente `api/database/init/NN_tema.sql` (numerado después de sus dependencias) y se aplican también a la base viva con el comando de arriba.

### Documentación

- Modelo de datos y tablas por dominio: [docs/desarrolladores/BASE-DE-DATOS.md](docs/desarrolladores/BASE-DE-DATOS.md)
- Operación, respaldos y migración a servidor: [docs/BASE-DE-DATOS.md](docs/BASE-DE-DATOS.md)
- Convenciones del esquema y usuarios demo: [api/database/README.md](api/database/README.md)

## Reglas de desarollo

- Usa Android skills para crear codigo de calidad, por capas y con el stack tecnologico de JEtpack (Room, COmpose, Hilt, etc)
- En cada pantalla se crearán interfaces siguiendo los lineamientos de Material Design 3
- 