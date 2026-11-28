# UnstDuels

A kit based duel plugin for UnstPvP, built for Paper 1.21.11 and Java 21.

## Features

Players can challenge each other through a Dialog, pick a kit, and set rounds, spectators, show health and drop items before the match starts. They can also queue for a kit through a chest GUI, spectate active matches, edit their own loadout layout and view their stats.

Kits are created and edited in game by admins. Kit settings use a Paper Dialog and kit contents use a chest GUI. Admin edits apply without a restart.

Matches use a state machine with QUEUED, STARTING, ACTIVE and ENDED. Each match copies its arena into a separate vertical offset and clears that copy when the match ends. The copy method sits behind an interface so another strategy can replace it.

Arena bounds are selected with a Golden Axe wand. Left click sets the lowest corner and right click sets the highest corner. Spawns are set with commands.

Sounds and particles are used for requests, accepts, kit saves and queue joins. Players can turn them off. When a duel is accepted, the kit icon replaces the totem in the animation. While queuing, the kit icon spins above the player's head as an item display.

Data is stored in a SQLite file on the server as base64 YAML. All database work runs async.

## Build

Run `gradle build`. The output is `build/libs/unstduels-0.1.0.jar`.

Place the jar in the server plugins folder. Paper resolves the SQLite driver from the `libraries` entry in `paper-plugin.yml`.

## Commands

Player commands:

- `/duel <player>` with alias `/unstduel`
- `/duelsettings`
- `/profile [player]`
- `/queue`
- `/kiteditor`
- `/spectate`

Admin commands:

- `/dueladmin`
- `/akd` with alias `/duelkit`
- `/duelreload`, `/duelconfig`, `/dueldebug`, `/duelsaveall`
- `/arenacreate`, `/arenadelete`, `/arenalist`, `/arenainfo`, `/arenasetspawn`, `/arenawand`, `/arenasave`, `/arenatest`, `/arenasetkits`
- `/duelsetlobby`, `/duelqueueadmin`, `/duelclearqueue`, `/duelcancel`, `/duelforce`, `/duelend`
- `/duelban`, `/duelunban`, `/duelbanlist`, `/duelresetstats`, `/dueltp`, `/duelannounce`

Permissions follow `unstduels.<area>.<action>`. The kit editor uses `unstduels.admin.kit.edit`.

Player facing text lives in `lang.yml` and uses MiniMessage.
