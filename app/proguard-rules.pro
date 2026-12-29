# No app-specific keep rules: nothing here is reached by reflection, and the
# libraries (Compose, Coil, coroutines) ship their own consumer rules.
# Broad "-keep class some.library.** { *; }" rules switch R8 off for that code.
