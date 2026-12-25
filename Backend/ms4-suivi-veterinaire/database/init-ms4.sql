-- Exécuté avec psql sur la base postgres, y compris pour un volume existant.
SELECT 'CREATE DATABASE veterinaire_db'
WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = 'veterinaire_db')
\gexec
