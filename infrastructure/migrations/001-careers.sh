#!/usr/bin/env bash
# Moves existing data to the new career list.
# Run once, with the services stopped, before starting the version that has the new career enums:
#   ./infrastructure/migrations/001-careers.sh
# Safe to run twice. Set PSQL to reach another database, e.g. PSQL="psql -h db.example -U gummi_user".
set -euo pipefail

PSQL="${PSQL:-docker exec -i gummi-postgres psql -U gummi_user}"

recategorize() { # database, table
  $PSQL -v ON_ERROR_STOP=1 -q -d "$1" <<SQL
ALTER TABLE $2 DROP CONSTRAINT IF EXISTS $2_career_category_check;
UPDATE $2 SET career_category = CASE career_category
  WHEN 'TECH_BUILDER' THEN 'SOFTWARE_ENGINEERING'
  WHEN 'CREATIVE_DESIGNER' THEN 'CREATIVE_DESIGN'
  WHEN 'VISUAL_MEDIA_CREATOR' THEN 'FILM_MAKING'
  WHEN 'CONTENT_DIGITAL_MARKETER' THEN 'CREATIVE_DESIGN'
  ELSE career_category END;
SQL
  echo "  $1.$2"
}

recategorize gummi_proof_db proof_submissions
recategorize gummi_proof_db challenges
recategorize gummi_learning_db learning_sessions
recategorize gummi_opportunity_db opportunities
recategorize gummi_user_db builder_profiles
