# Minecraft Legacy Online Fixes

A Java agent that brings the online features of old Minecraft versions (everything before 1.7.6) back to life.

These versions talk to web services that Mojang shut down long ago. As a result, players see no skins instead of their own, and servers can't run in online-mode. The agent sits inside the game JVM and converts knowingly dead requests to the modern Mojang services. As a side feature it allows you to simply override those services to your preffered ones.

It needs Java 8 or newer and doesn't modify the game files.

## What it fixes

- **Skins and capes** are now works again through obtaining modern Mojang profiles and extracting direct textures links from them. Modern 64x64 and slim skins are downgraded to the format the old versions understand.
- **Online mode** is restored by sending requests to a working session service.
- **Non-Latin usernames** are now supported even on Minecraft versions before 1.3. Mojang won't allow you to use Russian/Chinese/etc. usernames, but some other services could.
- **Let's Encrypt supported without CA fixer**. The agent carries the missing root certificates and uses them for its own requests only, the rest of the JVM is left untouched.

## How it works

The agent registers itself in the JVM as the handler of `http://` protocol, so it sees every made request before it leaves the game:

- A request for a skin or a cape is answered by the agent itself. It asks the configured service for the player's textures, downloads the image, converts the skin if needed and hands the result to the game.
- The `joinserver` and `checkserver` requests are passed on to the configured session service together with the original parameters of the game.
- Everything else goes out unchanged.

## Download

Get the jar from the [releases page](https://github.com/elyby/legacy-online-fixes/releases).

## Adding it to a launcher

There are two ways to turn the fixes on: attach the jar as a Java agent or start the game through your own entry. Both take the same [options](#options). With no options the fixes work with Mojang's services.

Messages of the fixes in the game log prefixed with `[legacy-online-fixes]`. The first of them says whether the fixes have been applied and with which options.

### From your own entry point

The launcher starts a small class of its own instead of the game's main class. This class turns the fixes on and then starts the game. It takes a bit more work than a Java agent, but it allows you to bypass non-latin usernames encoding, as described [below](#non-latin-usernames). Put the legacy-online-fixes jar on the classpath and call `OnlineFixes.apply(options)` before the game starts.

<details>
<summary>Code example</summary>

An entry point might look like this.

```java
import by.ely.legacy.online.OnlineFixes;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public final class GameEntrypoint {
    // java -cp <classpath> GameEntrypoint <game main class>
    // the game arguments come through stdin as UTF-8, one per line, an empty line ends them
    public static void main(String[] args) throws Exception {
        OnlineFixes.apply("minecraftVersion=1.5.2,launcher=MyLauncher/1.0");

        List<String> gameArgs = new ArrayList<>();
        BufferedReader stdin = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
        for (String line; (line = stdin.readLine()) != null && !line.isEmpty(); ) {
            gameArgs.add(line);
        }

        Class.forName(args[0])
            .getMethod("main", String[].class)
            .invoke(null, (Object) gameArgs.toArray(new String[0]));
    }
}
```

To start the game, the launcher puts this jar, the legacy-online-fixes jar and everything the game needs on the classpath, names `GameEntrypoint` as the main class and writes the game arguments to the standard input of the process:

```java
Process game = new ProcessBuilder(
    javaPath,
    "-cp", String.join(File.pathSeparator, entrypointJar, fixesJar, gameClasspath),
    "GameEntrypoint",
    gameMainClass
).start();

Writer stdin = new OutputStreamWriter(game.getOutputStream(), StandardCharsets.UTF_8);
for (String arg : gameArgs) { // username, session id, ...
    stdin.write(arg + "\n");
}
stdin.write("\n"); // an empty line ends the arguments
stdin.flush();
```

</details>

### As a Java agent

The more simple approach is run the game with one extra JVM argument:

```
-javaagent:legacy-online-fixes.jar=minecraftVersion=1.5.2,launcher=MyLauncher/1.0
```

`legacy-online-fixes.jar` is the path to the downloaded jar. Nothing else is required and the fixes themselves work the same. But the game still gets its arguments through the command line, so non-Latin usernames [can be lost on Windows](#non-latin-usernames).

If path to the jar or the config value contains a space, the whole argument must reach the JVM in one piece, so quote it when you build the command line as text: `"-javaagent:legacy-online-fixes.jar=launcher=My Launcher/1.0"`.

## Servers

A server in online mode checks every joining player with the `checkserver` request, which is dead as well. Add the agent to the server's start command the same way:

```
java -javaagent:legacy-online-fixes.jar=services=elyby,minecraftVersion=1.5.2 -jar minecraft_server.1.5.2.jar nogui
```

The server and its players must use the same session service: a player who joined through Ely.by can be confirmed only by Ely.by. Out of all the [options](#options) a server needs only `checkserver`, either from a preset or set directly.

## Options

Comma separated `key=value` pairs, e.g. `services=elyby,minecraftVersion=1.5.2,launcher=MyLauncher/1.0`. Values can't contain commas, every URL must have a schema: `http` or `https`.

If any option is invalid, all the fixes stay disabled and the reason is written to the log. There is no fallback to the defaults, because it could send the player's access token to a service nobody chose.

| Key                | Meaning                                                                                                                                                                                                    |
|--------------------|------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `services`         | Preset of the URLs. `mojang` by default. See [Presets](#presets) below.                                                                                                                                    |
| `uuids`            | URL that [exchanges player's `{username}` to their UUID](https://minecraft.wiki/w/Mojang_API#Query_player_information). Used together with `profiles`.                                                     |
| `profiles`         | URL that [returns the profile with the textures by player's `{uuid}`](https://minecraft.wiki/w/Mojang_API#Query_player's_skin_and_cape). Used together with `uuids`.                                       |
| `textures`         | URL that returns by player's `{username}` the `textures` object of the [decoded textures property](https://minecraft.wiki/w/Mojang_API#Query_player's_skin_and_cape) alone, without the profile around it. |
| `skins`            | URL of the [skin](https://minecraft.wiki/w/Skin) image by player's `{username}`. Used together with `capes`.                                                                                               |
| `capes`            | URL of the [cape](https://minecraft.wiki/w/Cape) image by player's `{username}`. Used together with `skins`.                                                                                               |
| `joinserver`       | URL of the legacy join request made by the client.                                                                                |
| `checkserver`      | URL of the legacy check of the joined player made by the server.                                                                               |
| `minecraftVersion` | Sent as the `minecraft_version` query parameter with every request of the fixes.                                                                                                                           |
| `launcher`         | Added to the User-Agent of every request of the fixes.                                                                                                       |

`{username}` and `{uuid}` in a URL are replaced with the name and the UUID of the player.

### Textures

Skins and capes are looked up by one of three schemes. The options of a scheme must be set together and can't be mixed with the options of another one.

| Options             | How the textures are found                                                                                                       |
|---------------------|----------------------------------------------------------------------------------------------------------------------------------|
| `uuids`, `profiles` | Two requests, as the Mojang API does: the username is exchanged for the UUID, then the profile gives the textures.               |
| `textures`          | One request that returns the textures by the username.                                                                           |
| `skins`, `capes`    | No lookup, the images are downloaded from these URLs directly. The skin model stays unknown, so slim skins are drawn as classic. |

The `uuids` URL must answer a GET request. Some services, e.g. implementations of authlib-injector, look the UUIDs up only with a POST request, so they can't be used for it.

The textures of a player are remembered for 5 minutes.

### Presets

`services` sets all the URL options at once:

- `mojang` (default):

  | Key           | Value                                                                        |
  |---------------|------------------------------------------------------------------------------|
  | `uuids`       | `https://api.minecraftservices.com/minecraft/profile/lookup/name/{username}` |
  | `profiles`    | `https://sessionserver.mojang.com/session/minecraft/profile/{uuid}`          |
  | `joinserver`  | `https://session.minecraft.net/game/joinserver.jsp`                          |
  | `checkserver` | `https://session.minecraft.net/game/checkserver.jsp`                         |

- `elyby`:

  | Key           | Value                                                           |
  |---------------|-----------------------------------------------------------------|
  | `textures`    | `https://skinsystem.ely.by/textures/{username}`                 |
  | `joinserver`  | `https://account.ely.by/api/minecraft/session/legacy/join`      |
  | `checkserver` | `https://account.ely.by/api/minecraft/session/legacy/hasJoined` |

Any other option overrides the value of the preset, wherever `services` stands among them, e.g. `services=mojang,uuids=https://example.com/{username}`. A texture scheme set in the options replaces the scheme of the preset as a whole, so `textures=https://skinsystem.ely.by/textures/{username}` alone takes the textures from Ely.by and keeps joining through Mojang.

## Non-Latin usernames

Mojang doesn't allow non-Latin usernames, but some alternative services, such as Ely.by, allow them. From the game's perspective there is no reason not to support them, and the agent fixes the unencoded username in the join request of the versions before 1.3. But two things stay out of reach of the fixes.

The first is the game itself: it can draw non-Latin letters only since 1.1, which brought the Unicode font along with the translations. In 1.0 and earlier non-ASCII letters are not shown, but users are still able to join servers and obtain their skins.

The second is the launcher: it must pass the username to the game intact. On Windows this fails when the username goes through the command line: Java [reads its arguments in the system encoding](https://bugs.openjdk.org/browse/JDK-8124977), so the letters missing from it are lost. For example, a Cyrillic username survives on a Russian Windows, but turns into `?` on an English one.

To fix this, start the JVM with your own entry point instead of the game's main class, as [described above](#from-your-own-entry-point).

## Building

```
./gradlew build
```

The jar appears in `build/libs`. The build needs JDK 17 or newer, because Gradle itself doesn't run on anything older. The jar is still compiled for Java 8.

The run the tests:

```
./gradlew test
```

## Credits

Inspired by the online fixes of [Prism Launcher](https://prismlauncher.org) by [TheKodeToad](https://github.com/TheKodeToad).

## License

Licensed under the [Apache License 2.0](LICENSE).
