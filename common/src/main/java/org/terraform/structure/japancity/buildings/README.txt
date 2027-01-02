Buildings for the Japanese castle town (package org.terraform.structure.japancity.buildings)

Every class has:
  public static void build(PopulatorDataAbstract data, Random rand, int minX, int minZ,
                           int sizeX, int sizeZ, int groundY, BlockFace front)
sizeX/sizeZ are world axes, front is the side facing the street. groundY is the surface block.
Nothing is placed outside the plot. "Minimum" is across the front x front to back.
Smaller plots get a stone lantern or trees instead.

Class        Minimum   Good size   Max height   What it is
CastleKeep   31x31     39x39       40           tenshu on ishigaki, moat and front bridge
Residence    15x17     27x27+      16           walled samurai house and garden, daimyo from 27x27
TownHouse    7x9       9x14        13           machiya: merchant, workshop, tea house, inn
Nagaya       5x6       any, fill   12           row houses and courtyard cottages filling the plot
SlumShack    5x5       6x8         11           cramped weathered shanties, tenements and alleys
Farmhouse    9x10      13x14       15           steep thatched minka, magariya and orchard cottages
RicePaddy    5x5       any         1            banked paddy with still water rows
Shrine       7x9       11x15       9            torii, path, lanterns and a small shrine
