# Psycho Clone: clones walk off and farm

The hoe's **Psycho Clone** clones no longer float in a ring around you.

## What they do now
- The 5 clones appear next to you, then **each one walks off on its own path**. Every clone picks its own random spot 5-14 blocks away and walks there along the ground, going up and down single blocks. Then it picks another spot.
- **On the farm**, each clone only heads for crops you can still harvest. As it walks it **cuts the crops it passes through**: they disappear on your screen and grow back like crops you harvest yourself. Green sparkles show where a crop was cut.
- **Away from the farm**, they wander around where they are.
- Rewards are the same as before: each clone pays one hoe harvest every 0.5 seconds for the 15 seconds. Clones stay where they are farming; they don't follow you.

## Optional settings (config.yml)
```yaml
abilities:
  psycho_clone:
    walk-speed: 0.2     # blocks per tick (0.2 = normal walking speed)
    harvest-ticks: 10   # how often each clone harvests
```

## Test
1. Upload the new jar and restart.
2. Stand in the farm with Psycho Clone equipped, then fire it (from /abilities, or by farming with Auto Abilities on).
3. The clones should split up and walk in different directions, swinging their hoes and leaving cut crops behind.
