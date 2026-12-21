# The app uses only platform JSON (org.json) and Compose, so no extra keep rules are needed.

# Calculation methods are looked up by name (CalculationMethod.valueOf), so keep the library's enums intact.
-keep enum com.batoulapps.adhan.** { *; }
