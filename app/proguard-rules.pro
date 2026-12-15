# Project-specific R8 rules.
# Compose, Lifecycle, Navigation and DataStore ship their own consumer rules.
# Add keep rules only for code reached by reflection.

# Credential Manager finds its Play services provider by reflection.
-if class androidx.credentials.CredentialManager
-keep class androidx.credentials.playservices.** {
  *;
}
