#!/usr/bin/env bash
# Instala Apache, PHP, MariaDB (MySQL), phpMyAdmin y la API en Amazon Linux 2023.
# Uso, dentro de la carpeta servidor-aws:  chmod +x instalar_amazon_linux.sh && ./instalar_amazon_linux.sh
set -e

DB_PASS="CambiaEstaClave123"     # clave del usuario "acceso" (lo usa la API)
ADMIN_PASS="AdminIot2026"        # clave del usuario "admin" (para entrar a phpMyAdmin)

echo ">> Instalando Apache, PHP y MariaDB..."
sudo dnf install -y httpd php php-fpm php-mysqlnd php-mbstring php-json php-xml mariadb105-server wget tar

sudo systemctl enable --now mariadb
sudo systemctl enable --now php-fpm
sudo systemctl enable --now httpd

echo ">> Creando base de datos y tablas..."
sudo mysql < db/schema.sql
sudo mysql -e "CREATE USER IF NOT EXISTS 'acceso'@'localhost' IDENTIFIED BY '${DB_PASS}';
               CREATE USER IF NOT EXISTS 'acceso'@'127.0.0.1' IDENTIFIED BY '${DB_PASS}';
               GRANT ALL PRIVILEGES ON control_acceso.* TO 'acceso'@'localhost';
               GRANT ALL PRIVILEGES ON control_acceso.* TO 'acceso'@'127.0.0.1';
               CREATE USER IF NOT EXISTS 'admin'@'localhost' IDENTIFIED BY '${ADMIN_PASS}';
               CREATE USER IF NOT EXISTS 'admin'@'127.0.0.1' IDENTIFIED BY '${ADMIN_PASS}';
               GRANT ALL PRIVILEGES ON *.* TO 'admin'@'localhost' WITH GRANT OPTION;
               GRANT ALL PRIVILEGES ON *.* TO 'admin'@'127.0.0.1' WITH GRANT OPTION;
               FLUSH PRIVILEGES;"
sed -i "s/^const DB_CLAVE .*/const DB_CLAVE   = '${DB_PASS}';/" api/config.php

echo ">> Copiando la API a /var/www/html/api..."
sudo rm -rf /var/www/html/api
sudo cp -r api /var/www/html/api

echo ">> Configurando Apache..."
echo '<Directory /var/www/html/api>
    AllowOverride All
    CGIPassAuth On
</Directory>' | sudo tee /etc/httpd/conf.d/api-acceso.conf >/dev/null

echo ">> Instalando phpMyAdmin..."
cd /tmp
wget -q -O phpmyadmin.tar.gz https://www.phpmyadmin.net/downloads/phpMyAdmin-latest-all-languages.tar.gz
rm -rf phpMyAdmin-*-all-languages
tar xzf phpmyadmin.tar.gz
sudo rm -rf /var/www/html/phpmyadmin
sudo mv phpMyAdmin-*-all-languages /var/www/html/phpmyadmin
SECRETO=$(head -c 64 /dev/urandom | base64 | tr -dc 'A-Za-z0-9' | head -c 32)
sudo tee /var/www/html/phpmyadmin/config.inc.php >/dev/null <<EOF
<?php
\$cfg['blowfish_secret'] = '${SECRETO}';
\$i = 1;
\$cfg['Servers'][\$i]['auth_type'] = 'cookie';
\$cfg['Servers'][\$i]['host'] = 'localhost';
\$cfg['TempDir'] = '/var/www/html/phpmyadmin/tmp';
EOF
sudo mkdir -p /var/www/html/phpmyadmin/tmp
sudo chown -R apache:apache /var/www/html/phpmyadmin /var/www/html/api
cd - >/dev/null

sudo systemctl restart php-fpm
sudo systemctl restart httpd

echo ">> Cargando datos de ejemplo..."
php db/datos_ejemplo.php

IP=$(curl -s --max-time 3 https://checkip.amazonaws.com || echo "TU-IP-PUBLICA")
echo ""
echo "Instalacion terminada."
echo "  API:        http://${IP}/api/salud"
echo "  phpMyAdmin: http://${IP}/phpmyadmin   (usuario: admin / clave: ${ADMIN_PASS})"
