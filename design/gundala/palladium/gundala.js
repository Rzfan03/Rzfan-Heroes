// Gundala Daya economy for the Palladium port.
// Daya lives in the tracked scoreboard objective `rzfan_daya` (0-100).
// Palladium gates abilities with objective_score conditions; this script is
// the only source of Daya: being struck by lightning while wearing the suit.
//
// API notes (verified against kubejs-fabric-2001.6.5):
//   entity.type              -> "minecraft:lightning_bolt" (String)
//   entity.runCommandSilent  -> runs the command AS the entity (@s works)
//   entity.headArmorItem ... -> ItemStack, stack.id is the item id
//   event.cancel()           -> throws EventExit, so it must be the LAST call
//   EntityEvents.hurt        -> damage is read-only in this KubeJS build; a
//                               reduced hit is re-applied as a /damage command

const SUIT_ITEMS = [
    'rzfanheroes:gundala_helmet',
    'rzfanheroes:gundala_chestplate',
    'rzfanheroes:gundala_leggings',
    'rzfanheroes:gundala_boots',
];
const ARMOR_SLOTS = ['headArmorItem', 'chestArmorItem', 'legsArmorItem', 'feetArmorItem'];
const OBJECTIVE = 'rzfan_daya';
const MAX_DAYA = 100;
const STRIKE_DAYA = 50;
const FALL_RECOVERY = 0.75;
const FATAL_SAVE_COST = 50;
const FATAL_SAVE_COOLDOWN_TICKS = 1200;
const STRIKE_RADIUS_SQR = 16;

function hasFullSuit(player) {
    try {
        for (let i = 0; i < ARMOR_SLOTS.length; i++) {
            const stack = player[ARMOR_SLOTS[i]];
            if (!stack || String(stack.id) !== SUIT_ITEMS[i]) return false;
        }
        return true;
    } catch (e) {
        return false;
    }
}

function objective(player) {
    try {
        return player.server.getScoreboard().getObjective(OBJECTIVE);
    } catch (e) {
        return null;
    }
}

function scoreEntry(player) {
    const obj = objective(player);
    if (!obj) return null;
    return player.server.getScoreboard().getOrCreatePlayerScore(
        player.getScoreboardName(), obj);
}

function getDaya(player) {
    try {
        const score = scoreEntry(player);
        return score ? score.getScore() : 0;
    } catch (e) {
        return 0;
    }
}

function setDaya(player, value) {
    try {
        const score = scoreEntry(player);
        if (!score) return;
        score.setScore(Math.max(0, Math.min(MAX_DAYA, Math.floor(value))));
    } catch (e) {}
}

function addDaya(player, amount) {
    setDaya(player, getDaya(player) + amount);
}

function flag(player, key) {
    try {
        return player.persistentData.getBoolean(key);
    } catch (e) {
        return false;
    }
}

function setFlag(player, key, value) {
    try {
        player.persistentData.putBoolean(key, value);
    } catch (e) {}
}

function damageId(source) {
    const parts = [];
    try { parts.push(String(source.getMsgId())); } catch (e) {}
    try { parts.push(String(source.type)); } catch (e) {}
    return parts.join(' ').toLowerCase();
}

function dropPendingFall(player) {
    let amount = 0;
    try {
        amount = player.persistentData.getDouble('gundala_pending_fall');
    } catch (e) {}
    if (amount <= 0) return;
    try { player.persistentData.putDouble('gundala_pending_fall', 0); } catch (e) {}
    // Re-apply the part of the fall that was not absorbed, with the same damage
    // type so armour/feather-falling still behave like a normal landing.
    setFlag(player, 'gundala_fall_passthrough', true);
    try {
        player.runCommandSilent('damage @s ' + amount.toFixed(2) + ' minecraft:fall');
    } finally {
        setFlag(player, 'gundala_fall_passthrough', false);
    }
}

// Serapan Petir: the palladium:damage_immunity ability cancels the strike
// before any hurt event, so the trigger is the bolt entity itself.
EntityEvents.spawned((event) => {
    const bolt = event.entity;
    if (!bolt || bolt.type !== 'minecraft:lightning_bolt') return;
    try {
        bolt.server.getPlayerList().getPlayers().forEach((player) => {
            if (!hasFullSuit(player)) return;
            if (player.distanceToSqr(bolt) > STRIKE_RADIUS_SQR) return;
            const before = getDaya(player);
            addDaya(player, STRIKE_DAYA);
            // A strike at full Daya is converted into extra healing instead of
            // being thrown away.
            player.heal(before >= MAX_DAYA ? 4 : 2);
            player.setRemainingFireTicks(0);
        });
    } catch (e) {
        console.warn('[gundala] strike handler error: ' + e);
    }
});

EntityEvents.hurt((event) => {
    const player = event.player;
    if (!player) return;

    let cancel = false;
    try {
        if (flag(player, 'gundala_fall_passthrough')) return;
        if (!hasFullSuit(player)) return;

        const id = damageId(event.source);
        const damage = event.damage;
        const daya = getDaya(player);

        // Palladium already blocks lightning damage; do not treat it as a
        // lethal hit here.
        if (id.indexOf('lightning') !== -1) return;
        if (damage <= 0) return;

        // Fall Recovery: absorb up to 75%, paid with 2 Daya per avoided point.
        if (id.indexOf('fall') !== -1 && daya > 0) {
            const absorbed = Math.min(damage * FALL_RECOVERY, daya / 2);
            const cost = Math.ceil(absorbed * 2);
            const remaining = damage - absorbed;
            setDaya(player, daya - cost);
            if (remaining <= 0) {
                cancel = true;
                return;
            }
            try { player.persistentData.putDouble('gundala_pending_fall', remaining); } catch (e) {}
            cancel = true;
            return;
        }

        // Fatal Save: survive a lethal non-void hit for 50 Daya (60 s cooldown).
        const voids = id.indexOf('outofworld') !== -1 || id.indexOf('generickill') !== -1;
        if (!voids && daya >= FATAL_SAVE_COST && damage >= player.health) {
            const now = player.level().getGameTime();
            let readyAt = 0;
            try { readyAt = player.persistentData.getLong('gundala_fatal_ready'); } catch (e) {}
            if (now >= readyAt) {
                setDaya(player, daya - FATAL_SAVE_COST);
                try {
                    player.persistentData.putLong('gundala_fatal_ready',
                        now + FATAL_SAVE_COOLDOWN_TICKS);
                } catch (e) {}
                player.setHealth(4);
                player.runCommandSilent(
                    'execute at @s run particle minecraft:end_rod ~ ~1 ~ 1.2 1.2 1.2 0.1 60 force');
                player.runCommandSilent(
                    'playsound minecraft:entity.lightning_bolt.thunder player @s ~ ~ ~ 0.7 1.4');
                cancel = true;
            }
        }
    } catch (e) {
        console.warn('[gundala] hurt handler error: ' + e);
    }

    // cancel() throws EventExit, so it must run outside the try/catch above.
    if (cancel) event.cancel();
});

// Daya decay is 0.5/s (1 point every 2 s) and applies with or without the suit.
// Addonpack scripts are also parsed for the client, where ServerEvents is not a
// valid script type, so registering it there throws -- that is expected.
try {
    ServerEvents.tick((event) => {
        try {
            event.server.getPlayers().forEach((player) => {
                dropPendingFall(player);
                if (event.tick % 40 !== 0) return;
                const daya = getDaya(player);
                if (daya > 0) setDaya(player, daya - 1);
            });
        } catch (e) {}
    });
} catch (e) {
    // client pass: nothing to tick here
}
