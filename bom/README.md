# CommandsAPI BOM (Bill of Materials)

This module provides a BOM (Bill of Materials) for CommandsAPI, making it easier to manage consistent versions across all CommandsAPI modules.

## Usage

### Gradle (Kotlin DSL)

```kotlin
dependencies {
    // Import the BOM
    implementation(platform("dev.traqueur.commands:bom:VERSION"))

    // Then add dependencies without specifying versions
    implementation("dev.traqueur.commands:core")
    implementation("dev.traqueur.commands:platform-bukkit")
    implementation("dev.traqueur.commands:platform-velocity")
    implementation("dev.traqueur.commands:platform-jda")
    implementation("dev.traqueur.commands:addon-annotations")
}
```

### Gradle (Groovy DSL)

```groovy
dependencies {
    // Import the BOM
    implementation platform('dev.traqueur.commands:bom:VERSION')

    // Then add dependencies without specifying versions
    implementation 'dev.traqueur.commands:core'
    implementation 'dev.traqueur.commands:platform-bukkit'
    implementation 'dev.traqueur.commands:platform-velocity'
    implementation 'dev.traqueur.commands:platform-jda'
    implementation 'dev.traqueur.commands:addon-annotations'
}
```

### Maven

```xml
<dependencyManagement>
    <dependencies>
        <dependency>
            <groupId>dev.traqueur.commands</groupId>
            <artifactId>bom</artifactId>
            <version>VERSION</version>
            <type>pom</type>
            <scope>import</scope>
        </dependency>
    </dependencies>
</dependencyManagement>

<dependencies>
    <!-- Then add dependencies without specifying versions -->
    <dependency>
        <groupId>dev.traqueur.commands</groupId>
        <artifactId>core</artifactId>
    </dependency>
    <dependency>
        <groupId>dev.traqueur.commands</groupId>
        <artifactId>platform-bukkit</artifactId>
    </dependency>
    <dependency>
        <groupId>dev.traqueur.commands</groupId>
        <artifactId>platform-velocity</artifactId>
    </dependency>
    <dependency>
        <groupId>dev.traqueur.commands</groupId>
        <artifactId>platform-jda</artifactId>
    </dependency>
    <dependency>
        <groupId>dev.traqueur.commands</groupId>
        <artifactId>addon-annotations</artifactId>
    </dependency>
</dependencies>
```

## Benefits

Using the BOM provides several advantages:

1. **Version Consistency**: All CommandsAPI modules will use compatible versions
2. **Simplified Dependency Management**: No need to specify versions for each module
3. **Easier Updates**: Update all modules by changing only the BOM version
4. **Reduced Conflicts**: Ensures all modules work together correctly

## Available Modules

The BOM manages versions for the following modules:

- `core` - Core functionality and API
- `platform-bukkit` - Bukkit, Spigot and Paper platform support
- `platform-velocity` - Velocity proxy platform support
- `platform-jda` - JDA (Discord) platform support
- `addon-annotations` - Annotation-based command registration
- `addon-adventure` - Adventure component messages