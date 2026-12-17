# Apple Watch (Fabric, Minecraft 1.21.11)

Craft: leather above and below, a clock in the middle, iron ingots left and right.
Right-click the watch to open it. Tabs: Time, Fit, GPS, Stop, Env.

## Build
Needs JDK 21 and Gradle 9.2+.
    gradle wrapper     (once, to generate ./gradlew)
    ./gradlew build
The jar appears in build/libs/. Put it in .minecraft/mods/ with Fabric Loader 0.18.4+ and Fabric API 0.141.3+1.21.11.

## No local setup? Get the jar from GitHub
Push this folder to a new GitHub repo (the .github/workflows/build.yml is included),
open the Actions tab, run "Build jar", and download the `applewatch-jar` artifact.
Use applewatch-1.0.0.jar (not the -sources jar).
