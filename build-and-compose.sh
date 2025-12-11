#!/bin/bash

echo "Running docker compose down"
docker compose down

echo $'\nBuilding services'

if [ -d secure-api-gateway ]; then
    echo "Entering secure-api-gateway"
    cd secure-api-gateway || exit
    ./gradlew build -x test
    cd ..
fi

for dir in *service*/; do
    if [ -d "$dir" ]; then
        echo "Entering $dir"
        cd "$dir" || exit
        ./gradlew build -x test
        cd ..
    fi
done

echo "Starting docker compose in detach mode"
docker compose --env-file=.env up --build -d
