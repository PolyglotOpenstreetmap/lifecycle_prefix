# Lifecycle prefix

A [JOSM](https://josm.openstreetmap.de) plugin to add, change and remove [lifecycle prefixes](https://wiki.openstreetmap.org/wiki/Lifecycle_prefix) on tags without typing them: `building=yes` becomes `demolished:building=yes`, `disused:shop=bakery` becomes `abandoned:shop=bakery`.

![The window with the prefix and the tags that change](docs/change-lifecycle-prefix.png)

## Use

Select one or more objects and choose *More tools → Change lifecycle prefix…* (Alt+Shift+X). Or right-click one or more tags in the *Tags/Memberships* panel, to change only those.

- Choose the prefix from the list, or type its first letter: `proposed`, `planned`, `construction`, `disused`, `abandoned`, `ruins`, `demolished`, `razed`, `removed`, `destroyed` or `was`. *No prefix* takes the prefix away. The plugin remembers your last choice.
- A prefix that is there already is replaced. `disused:shop` never becomes `abandoned:disused:shop`.
- The table shows what changes. Tick or untick any tag.
- Tags that tell what the object is, such as `building`, `shop` or `railway`, have a tick at first. Names and addresses do not.
- A building with a closed shop keeps its `building` tag. If it is demolished, both change.
- If the new key is there already with another value, the table says so, and there is no tick.
- Everything is undone in one step.

## Misspelled prefixes

The validator finds prefixes such as `demolised:building` or `abandonned:railway`, and can correct them.

## Being built

For `building`, `highway`, `landuse` and `railway`, *construction* gives the two tags that JOSM's validator asks for: `railway=tram` becomes `railway=construction` + `construction=tram`. Other tags get the prefix, such as `construction:shop`. The plugin also reads the two tags, so *No prefix* makes it `railway=tram` again. It keeps the prefix if the value is `yes`, or if the object has another `construction` tag already.

## Not included

`highway=proposed` + `proposed=residential` is another way of tagging. The plugin does not convert to or from it.

## Build

Put this repository in `josm/plugins/lifecycle_prefix` of a [JOSM development setup](https://josm.openstreetmap.de/wiki/DevelopersGuide/DevelopingPlugins) and run `ant clean dist`. `ant test` runs the tests.

Suggestions and pull requests are welcome.

## License

GPL v2 or later, the same as JOSM.
