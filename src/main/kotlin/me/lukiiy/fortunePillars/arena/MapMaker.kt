package me.lukiiy.fortunePillars.arena

import me.lukiiy.fortunePillars.Modifiers
import org.bukkit.*
import org.bukkit.entity.Marker
import org.bukkit.generator.ChunkGenerator
import java.util.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

class MapMaker {
    fun create(): World? {
        val creator = WorldCreator("pillars_" + UUID.randomUUID()).generator(VoidGen()).generateStructures(false).environment(World.Environment.NORMAL).type(WorldType.FLAT)

        val world = creator.createWorld()?.apply {
            setGameRule(GameRules.SPAWN_MOBS, false)
            setGameRule(GameRules.ADVANCE_WEATHER, false)
            setGameRule(GameRules.SPECTATORS_GENERATE_CHUNKS, false)
            isAutoSave = false
            spawnLocation = Location(this, 0.0, 97.0, 0.0).toCenterLocation()
        } ?: return null

        return world
    }

    class VoidGen : ChunkGenerator()

    companion object {
        const val PI2 = PI * 2

        fun genPillars(center: Location, totalPoints: Int, initialRadius: Int, vararg modifiers: Modifiers): List<Location> {
            val world = center.world ?: return emptyList()
            val top = ArrayList<Location>(totalPoints)
            var pointsRemaining = totalPoints
            var currentIdx = 0
            val portals = Modifiers.PORTALS in modifiers

            while (pointsRemaining > 0) {
                val ringCapacity = 8 + (currentIdx * 4)
                val ringPoints = minOf(pointsRemaining, ringCapacity)
                val currentRadius = initialRadius + (currentIdx * 8) // ring spacing!
                val angleStep = PI2 / ringPoints

                repeat(ringPoints) {
                    val angle = it * angleStep

                    // calculate coords
                    val x = (center.x + floor(currentRadius * cos(angle))).toInt()
                    val z = (center.z + floor(currentRadius * sin(angle))).toInt()

                    for (y in 32..96) world.getBlockAt(x, y, z).setType(Material.BEDROCK, false)

                    if (portals) {
                        fun generatePortal(y: Int) {
                            for (dx in -2..2) {
                                for (dz in -2..2) {
                                    world.getBlockAt(x + dx, y, z + dz).setType(Material.SCULK, false)
                                }
                            }

                            world.spawn(Location(world, x + .5, y + 1.0, z + .5), Marker::class.java) { m -> m.addScoreboardTag("Portal") }
                        }

                        generatePortal(32)
                        generatePortal(116)
                    }

                    top.add(Location(world, x + .5, 97.0, z + .5))
                }

                pointsRemaining -= ringPoints
                currentIdx++
            }

            if (modifiers.contains(Modifiers.LAVA_FLOOD)) {
                val lavaRadius = initialRadius + 8

                for (dx in -lavaRadius..lavaRadius) {
                    for (dz in -lavaRadius..lavaRadius) {
                        if (dx * dx + dz * dz <= lavaRadius * lavaRadius) {
                            val block = world.getBlockAt(center.blockX + dx, 32, center.blockZ + dz)

                            if (block.type.isAir) block.setType(Material.LAVA, false)
                        }
                    }
                }
            }

            return top
        }

        fun getBounds(center: Location, totalPoints: Int, initialRadius: Int): MapBounds {
            var points = totalPoints
            var ring = 0

            while (points > 0) {
                val ringCapacity = 8 + ring * 4

                points -= ringCapacity
                ring++
            }

            val outerRadius = initialRadius + (ring - 1) * 8

            return MapBounds(center, outerRadius + 8, 112)
        }
    }
}