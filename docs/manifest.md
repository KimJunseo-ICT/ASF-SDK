# Experimental pack manifest v1

The top-level object contains schemaVersion (1), a namespaced id, a non-empty name, and an array of items. Each item has a unique namespaced id, a footprint with integer width and height (1–64), and a boolean rotatable flag. Optional states map lowercase labels to alternative footprints. Unknown fields are rejected.

State labels are author-defined symbolic labels, not Minecraft state predicates. A future game-side adapter will supply a state label from a validated in-game item. Unknown labels fall back to the default footprint. Rotation swaps width and height when permitted. Grid placement checks occupancy, not inventory mutation; game-side acceptance and synchronization are outside the SDK.

Multiple packs are not yet merged. Version 1 is provisional and may change before stable release.