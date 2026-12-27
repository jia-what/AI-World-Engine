#!/bin/bash
# Fills a new database: with the copy in import/backup.sql if there is one, otherwise with the tables and sample scenarios.
set -e
run() {
    mysql --default-character-set=utf8mb4 -uroot -p"$MYSQL_ROOT_PASSWORD" ai_english_learning < "$1"
}
if [ -f /import/backup.sql ]; then
    echo "Importing backup.sql"
    run /import/backup.sql
else
    echo "Creating the tables and the sample scenarios"
    run /db/schema.sql
    run /db/data.sql
fi
