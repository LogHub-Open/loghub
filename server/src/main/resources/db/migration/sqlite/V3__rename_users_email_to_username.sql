-- O login do admin é um nome de usuário (padrão admin), não um e-mail.
ALTER TABLE users RENAME COLUMN email TO username;
