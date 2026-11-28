#!/bin/sh
# Run once from the backend/ folder: sh setup.sh
set -e
docker compose build
if [ ! -d src ]; then
  docker compose run --rm --no-deps -w /var/www app composer create-project laravel/laravel src
fi
docker compose run --rm --no-deps app sh -c "composer require filament/filament kreait/laravel-firebase --no-interaction && php artisan install:api --no-interaction"
cp -R overlay/. src/
docker compose run --rm --no-deps app sh -c "sed -i 's/^DB_CONNECTION=.*/DB_CONNECTION=pgsql/;s/^# DB_HOST=.*/DB_HOST=db/;s/^# DB_PORT=.*/DB_PORT=5432/;s/^# DB_DATABASE=.*/DB_DATABASE=blumen/;s/^# DB_USERNAME=.*/DB_USERNAME=blumen/;s/^# DB_PASSWORD=.*/DB_PASSWORD=blumen/' .env"
docker compose up -d db
sleep 5
docker compose run --rm app php artisan migrate --force
docker compose run --rm app php artisan test
echo "Done. Start with: docker compose up"
