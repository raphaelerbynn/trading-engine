#!/usr/bin/env bash

# Creates a database with accompanying user for each microservice which requires one

set -eu

if [ -n "$DATABASES" ]; then
    echo "Creating databases"
    for db in $(echo $DATABASES | tr ':' ' '); do
        local database=$(echo $db | tr ',' ' ' | awk '{print $1}')
        local owner=$(echo $db | tr ',' ' ' | awk '{print $2}')
        local password=$(echo $db | tr ',' ' ' | awk '{print $3}')

        echo "  Creating database '$database'"

        psql -v ON_ERROR_STOP=1 --dbname "$POSTGRES_DB" <<-EOSQL
            \c postgres
            CREATE USER $owner PASSWORD '$password';
            CREATE DATABASE $database;
            GRANT ALL PRIVILEGES ON DATABASE $database TO $owner;
            \c $database
            GRANT ALL PRIVILEGES ON ALL TABLES IN SCHEMA public TO $owner;
            GRANT ALL PRIVILEGES ON ALL SEQUENCES IN SCHEMA public TO $owner;
            GRANT ALL PRIVILEGES ON ALL FUNCTIONS IN SCHEMA public TO $owner;
            GRANT USAGE ON SCHEMA public to $owner;
            GRANT CREATE ON SCHEMA public to $owner;
EOSQL

    done
    echo "Databases created"
fi
