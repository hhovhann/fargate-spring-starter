# Booking files

> Explained in the demo, not built. See the [mission](../mission.md).

Older hotel systems often deliver bookings as files in a shared folder. Reading such a folder looks easy and goes wrong quietly.

| | Simple way | Safe way |
|---|---|---|
| Crash while reading | The file is deleted already, its bookings are lost | Save all bookings first, then move the file to `done` |
| Same file twice | Every booking is doubled | The content is recognised and skipped |
| Half-written file | Half of the bookings are read | Only finished files are read |
| Broken file | Nobody notices | Moved to `failed`, printed and counted |
| Two copies of the app | Both read the same file | One copy takes a file, the other skips it |
| Old files | Private data stays for years | Deleted after a set time |

## Requirements

- **F-1** A file is saved completely or not at all.
- **F-2** A file leaves the folder only after its bookings are saved.
- **F-3** A file with content we already had is moved away, and changes nothing.
- **F-4** A file that is still being written is left alone.
- **F-5** A file we cannot read goes to `failed`. The others continue.
- **F-6** Files in `done` and `failed` are deleted after a configured time.
- **F-7** Only the booking facts are taken from a file. Guest and card data are neither saved nor printed.

The file format is our own simple sample, because the real one is not known.
