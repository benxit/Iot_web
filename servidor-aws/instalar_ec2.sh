#!/usr/bin/env bash
# Instala Apache, PHP, MySQL, phpMyAdmin y la API en una instancia EC2 (Ubuntu 24.04).
# Uso, dentro de la carpeta servidor-aws:  chmod +x instalar_ec2.sh && ./instalar_ec2.sh
set -e

# En Amazon Linux se usa el otro instalador
if command -v dnf >/dev/null 2>&1 && ! command -v apt-get >/dev/null 2>&1; then
  exec ./instalar_amazon_linux.sh
fi

DB_PASS="CambiaEstaClave123"     # clave del usuario MySQL "acceso" (lo usa la API)
ADMIN_PASS="AdminIot2026"        # clave del usuario MySQL "admin" (para entrar a phpMyAdmin)

export DEBIAN_FRONTEND=noninteractive

echo ">> Instalando Apache, PHP y MySQL..."
sudo apt-get update -y
sudo -E apt-get install -y apache2 php libapache2-mod-php php-mysql php-mbstring mysql-server curl

echo ">> Creando base de datos y tablas..."
sudo mysql < db/schema.sql
sudo mysql -e "CREATE USER IF NOT EXISTS 'acceso'@'localhost' IDENTIFIED BY '${DB_PASS}';
               GRANT ALL PRIVILEGES ON control_acceso.* TO 'acceso'@'localhost';
               CREATE USER IF NOT EXISTS 'admin'@'localhost' IDENTIFIED BY '${ADMIN_PASS}';
               GRANT ALL PRIVILEGES ON *.* TO 'admin'@'localhost' WITH GRANT OPTION;
               FLUSH PRIVILEGES;"
sed -i "s/^const DB_CLAVE .*/const DB_CLAVE   = '${DB_PASS}';/" api/config.php

echo ">> Instalando phpMyAdmin..."
echo "phpmyadmin phpmyadmin/dbconfig-install boolean true" | sudo debconf-set-selections
echo "phpmyadmin phpmyadmin/mysql/app-pass password ${ADMIN_PASS}" | sudo debconf-set-selections
echo "phpmyadmin phpmyadmin/app-password-confirm password ${ADMIN_PASS}" | sudo debconf-set-selections
echo "phpmyadmin phpmyadmin/reconfigure-webserver multiselect apache2" | sudo debconf-set-selections
sudo -E apt-get install -y phpmyadmin
if [ ! -e /etc/apache2/conf-enabled/phpmyadmin.conf ]; then
  sudo ln -sf /etc/phpmyadmin/apache.conf /etc/apache2/conf-available/phpmyadmin.conf
  sudo a2enconf phpmyadmin >/dev/null
fi

echo ">> Copiando la API a /var/www/html/api..."
sudo rm -rf /var/www/html/api
sudo cp -r api /var/www/html/api

echo ">> Configurando Apache..."
sudo a2enmod rewrite >/dev/null
echo '<Directory /var/www/html/api>
    AllowOverride All
</Directory>' | sudo tee /etc/apache2/conf-available/api-acceso.conf >/dev/null
sudo a2enconf api-acceso >/dev/null
sudo systemctl restart apache2

echo ">> Cargando datos de ejemplo..."
php db/datos_ejemplo.php

IP=$(curl -s --max-time 3 https://checkip.amazonaws.com || echo "TU-IP-PUBLICA")
echo ""
echo "Instalacion terminada."
echo "  API:        http://${IP}/api/salud"
echo "  phpMyAdmin: http://${IP}/phpmyadmin   (usuario: admin / clave: ${ADMIN_PASS})"
