# Worlds Unknown

![Banner](src/main/resources/assets/worlds_unknown/banner.png)

Worlds Unknown allows you to reset the world periodically outside a given radius, so fresh content is always just
outside your home. Once you run the mod once, this can be configured to work automatically.

## Reseed Command

By running **/reseed**, you can set up your world to reset outside the radius specified in the config file. After your
world restarts, it will use a new seed to generate the world. **Note:** This can cause some biome blending issues, as
everything at the edge of the border is freshly generated.

Any players or tamed entities outside the radius after a reset will be teleported to the world spawn, so they will be
safe from the refreshed chunks. All other entities will be purged.

## Safe Border

The edge of the safe area is drawn with purple particles, so players can see where the world will be reset. The border
follows chunk edges, matching exactly which chunks are kept, and is only shown in dimensions listed in
**resetDimensions**. It only needs to be installed on the server.

If **showSafeBorder** is turned off in the config, ops can still see the border themselves with **/reseed border**
(toggle), **/reseed border on** or **/reseed border off**. This setting is per player and is kept across restarts.

## Default Properties

```
{
  "radius": 1024,
  "autoReseedIntervalMinutes": 10080,
  "autoReseedEnabled": false,
  "rescuePets": true,
  "endCentralIslandRadius": 256,
  "showSafeBorder": true,
  "resetDimensions": [
    "minecraft:overworld"
  ]
}
```

**Radius** - The number of blocks from the world spawn that will be safe when the world is reseeded\
**autoReseedIntervalMinutes** - The number of minutes between automatic reseeds. Default is 7 days (10080 minutes). This
will include time when the world/server is not up and running.\
**autoReseedEnabled** - Whether or not the world seed will change automatically.\
**rescuePets** - Whether or not tamed entities will be teleported to the world spawn when the world is reseeded.\
**endCentralIslandRadius** - The radius in The End dimension that will persist after a world is reseeded. This will only
be used if The End is added to **resetDimensions**\
**showSafeBorder** - Whether or not the edge of the safe area is shown to all players.\
**resetDimensions** - A list of dimensions that will be reset when the world is reseeded. If you wish for another modded
dimension to be reset, add that dimension to this list.