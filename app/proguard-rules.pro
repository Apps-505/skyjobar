# Règles R8 spécifiques à Skyjobar.
# Compose, Room, Koin et kotlinx-serialization fournissent leurs propres règles consommateur.

# kotlinx-datetime cite une classe de java.time absente d'Android, dans une branche jamais exécutée sur Android.
-dontwarn java.time.zone.ZoneRulesProvider
