# Manga Happiness extension

An extension for [Komikku](https://github.com/komikku-app/komikku) and
[Mihon](https://github.com/mihonapp/mihon) that reads the library of your own
[Manga Happiness](https://github.com/manga-happiness/manga-happiness) server through its reading API.

It only reads. It shows the works of your personal library on the server that have chapters
downloaded there, and only those chapters. It never records reading progress, downloads chapters on the server or
reads online through the server.

## Requirements

- Komikku 1.14.2 or newer, or a current Mihon: the extension uses extension library 1.6.
- A Manga Happiness server you can reach from the phone.
- A reading API key of your account on that server.

## Install

1. In Komikku, open **Settings > Browse > Extension repos**, choose **Add** and enter
   `https://raw.githubusercontent.com/manga-happiness/keiyoushi-extension-source/repo/index.pb`.
2. Open **Browse > Extensions**, install **Manga Happiness** and trust it when the app asks.

## Create an API key

In Manga Happiness, open **Preferences > API keys**, create a key with the `reading` scope and copy
it. The server shows it only once.

## Configure the source

Open the settings of the Manga Happiness source in the app:

- **Server address**: the address you open Manga Happiness at, with its path prefix if it has one,
  such as `https://example.com` or `https://example.com/manga`. Only `http` and `https` are
  accepted.
- **API key**: the key you created. It is sent only to that address, in the `X-API-Key` header.
- **Hide NSFW works**: on by default. It leaves NSFW works out of the list and the search results.

## Good to know

- Only works with chapters downloaded on the server appear, and only those chapters. Download them in Manga
  Happiness first. A server from before the reading API's `downloaded` filter lists every work of the library.
- Use `https` whenever the server is reachable from outside your home network: over plain `http`
  anyone on the network path can read the API key.
- The key is saved in the app's private source settings. App backups leave it out unless you choose
  to include private settings; a backup made that way contains the key. If a key may have leaked,
  revoke it in Manga Happiness and create another one.
- After changing the server address, covers come back once the app refreshes each work. Your
  library, chapters and downloads keep working without a migration.

## License

Original code is under the MIT license (`LICENSE`). The build infrastructure and the extension
runtime are adapted from [Keiyoushi extensions-source](https://github.com/keiyoushi/extensions-source)
under the Apache License 2.0; see `THIRD_PARTY_NOTICES.md`.
