// Gundala Daya economy for the Palladium port.
// Daya lives in the scoreboard objective `rzfan_daya` (0-100); Palladium gates
// abilities with objective_score conditions. This script is the only Daya
// source: being struck by lightning while wearing the full suit.
//
// All scoreboard work goes through runCommandSilent (the KubeJS entity API),
// and every server/raw access is guarded: addonpack scripts also run on the
// client pass, where there is no server and no scoreboard.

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

let serverTick = 0;
let objectiveEnsured = false;
let lastStrikeTick = -1000;

function cmd(player, command) {
    try {
        return player.runCommandSilent(command);
    } catch (e) {
        return 0;
    }
}

function ensureObjective(player) {
    if (objectiveEnsured) return;
    objectiveEnsured = true;
    cmd(player, 'scoreboard objectives add ' + OBJECTIVE + ' dummy');
}

function getDaya(player) {
    const value = cmd(player, 'scoreboard players get @s ' + OBJECTIVE);
    return typeof value === 'number' && value > 0 ? Math.floor(value) : 0;
}

function setDaya(player, value) {
    ensureObjective(player);
    const clamped = Math.max(0, Math.min(MAX_DAYA, Math.floor(value)));
    cmd(player, 'scoreboard players set @s ' + OBJECTIVE + ' ' + clamped);
}

function toArray(list) {
    const out = [];
    try {
        for (let i = 0; i < list.size(); i++) out.push(list.get(i));
        return out;
    } catch (e) {}
    try {
        for (let i = 0; i < list.length; i++) out.push(list[i]);
        return out;
    } catch (e) {}
    try {
        list.forEach((item) => out.push(item));
    } catch (e) {}
    return out;
}

function playersOf(event) {
    try {
        const server = event.server;
        if (server) {
            try {
                const list = server.getPlayerList().getPlayers();
                if (list) return toArray(list);
            } catch (e) {}
            try {
                const list = server.getPlayers();
                if (list) return toArray(list);
            } catch (e) {}
        }
    } catch (e) {}
    try {
        const level = event.level;
        if (level && level.players) return toArray(level.players);
    } catch (e) {}
    return [];
}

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

function isNear(player, bolt) {
    try {
        return player.distanceToSqr(bolt) <= STRIKE_RADIUS_SQR;
    } catch (e) {
        return true;
    }
}

function grantStrike(player) {
    if (serverTick - lastStrikeTick < 20) return;
    lastStrikeTick = serverTick;
    const before = getDaya(player);
    setDaya(player, before + STRIKE_DAYA);
    // A strike at full Daya becomes extra healing instead of being wasted.
    cmd(player, 'effect give @s minecraft:instant_health 1 ' + (before >= MAX_DAYA ? 1 : 0) + ' true');
    try { player.setRemainingFireTicks(0); } catch (e) {}
    console.info('[gundala] lightning strike: +50 Daya (now ' + getDaya(player) + ')');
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

function playerHealth(player) {
    try {
        const health = player.health;
        if (typeof health === 'number') return health;
    } catch (e) {}
    return 20;
}

function dropPendingFall(player) {
    let amount = 0;
    try {
        amount = player.persistentData.getDouble('gundala_pending_fall');
    } catch (e) {}
    if (amount <= 0) return;
    try { player.persistentData.putDouble('gundala_pending_fall', 0); } catch (e) {}
    // Re-apply the absorbed remainder as a normal fall hit so armour and
    // feather falling still behave like a landing.
    setFlag(player, 'gundala_fall_passthrough', true);
    try {
        cmd(player, 'damage @s ' + amount.toFixed(2) + ' minecraft:fall');
    } finally {
        setFlag(player, 'gundala_fall_passthrough', false);
    }
}

// Serapan Petir: palladium:damage_immunity cancels the strike damage, so the
// trigger is the bolt entity itself (plus the hurt path below as a fallback;
// grantStrike dedupes the two).
EntityEvents.spawned((event) => {
    const bolt = event.entity;
    if (!bolt || bolt.type !== 'minecraft:lightning_bolt') return;
    try {
        const boltPlayers = playersOf(event);
        if (boltPlayers.length === 0) return;
        boltPlayers.forEach((player) => {
            if (!isNear(player, bolt)) return;
            if (!hasFullSuit(player)) {
                console.info('[gundala] strike ignored: full suit not worn');
                return;
            }
            grantStrike(player);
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

        // Lightning: Palladium's immunity already blocks the damage, but if
        // this handler still sees the hit, count it as a strike.
        if (id.indexOf('lightning') !== -1) {
            grantStrike(player);
            return;
        }
        if (damage <= 0) return;

        // Fall Recovery: absorb up to 75%, paid with 2 Daya per avoided point.
        if (id.indexOf('fall') !== -1 && daya > 0) {
            const absorbed = Math.min(damage * FALL_RECOVERY, daya / 2);
            const cost = Math.ceil(absorbed * 2);
            const remaining = damage - absorbed;
            setDaya(player, daya - cost);
            if (remaining > 0) {
                try { player.persistentData.putDouble('gundala_pending_fall', remaining); } catch (e) {}
            }
            cancel = true;
            return;
        }

        // Fatal Save: survive a lethal non-void hit for 50 Daya (60 s cooldown).
        const voids = id.indexOf('outofworld') !== -1 || id.indexOf('generickill') !== -1;
        if (!voids && daya >= FATAL_SAVE_COST && damage >= playerHealth(player)) {
            let now = serverTick;
            let readyAt = 0;
            try { readyAt = player.persistentData.getLong('gundala_fatal_ready'); } catch (e) {}
            if (now >= readyAt) {
                setDaya(player, daya - FATAL_SAVE_COST);
                try {
                    player.persistentData.putLong('gundala_fatal_ready',
                        now + FATAL_SAVE_COOLDOWN_TICKS);
                } catch (e) {}
                try { player.setHealth(4); } catch (e) {}
                cmd(player, 'particle minecraft:end_rod ~ ~1 ~ 1.2 1.2 1.2 0.1 60 force');
                cmd(player, 'playsound minecraft:entity.lightning_bolt.thunder player @s ~ ~ ~ 0.7 1.4');
                console.info('[gundala] Fatal Save triggered');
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
// Addonpack scripts are also parsed for the client, where ServerEvents is not
// a valid script type, so registering it there throws -- that is expected.
try {
    ServerEvents.tick((event) => {
        serverTick++;
        try {
            const onlinePlayers = playersOf(event);
            onlinePlayers.forEach((player) => {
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
