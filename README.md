# Pronouns
This is a mod developed by Ashstashp. This mod mixed [PronounDB](https://pronoundb.org) and local storage to make player pronouns easier to know and remember!

## Requirements
- Minecraft 26.4.1
- Fabric Loader
- Fabric API

> [!NOTE]
> Although this is a client-side mod, it is not guaranteed to work on every server, and some servers may even prohibit its use.
> Please read server policies regarding client-side mods and sending player data before use.

## Installation
To install, simply download the `.jar` file and insert it into the `mods` folder!

## Commands
This mod include it's own set of custom, client side commands to help users get the best experience possible!
All commands are under the `/pronouns` prefix. Below are the commands and their descriptions.

- `set <user> <pronouns>`: This command sets a users pronouns and saves it to the device local storage. This way, not everyone needs a PronounDB account to have their pronouns to show!
- `remove <user>`: This command removes a user from the local storage.
- `refresh`: This command refreshes PronounDB (if enabled) and local storage pronouns.
- `showMessages <true/false>`: This command can choose whether chat messages appear when joining a server, or when a user joins a server you're in! This also affects the `refresh` command output.
- `sendRequests <true/false>`: This command toggles whether the mod utilizes PronounDB.

## Privacy
> [!IMPORTANT]
> This mod sends the UUIDs of players on any server you join, including your own, to the PronounDB API to find any connected accounts’ pronouns.
> These request happen automatically and cannot be disabled, though a toggle may be implemented in the future. Within these requests, PronounDB may also see your IP address.
> PronounDB is a third-party service that has no affiliation with Ashstashp or her organizations. See its [privacy policy](https://pronoundb.org/privacy) for more.

## License
Pronouns is licensed under the [MIT License](LICENSE) (c) 2027 Ashstashp. All third-party code and libraries keep their original licenses.
