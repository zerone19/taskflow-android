const EIGHT_DIGITS = /^\d{8}$/;
const MAX_BODY_BYTES = 64 * 1024;
const MAX_MESSAGE_LENGTH = 2000;
const MAX_MESSAGES_PER_PULL = 200;

function json(data, status = 200) {
  return new Response(JSON.stringify(data), {
    status,
    headers: {
      "content-type": "application/json; charset=utf-8",
      "cache-control": "no-store",
    },
  });
}

async function sha256Hex(input) {
  const bytes = new TextEncoder().encode(input);
  const digest = await crypto.subtle.digest("SHA-256", bytes);
  return Array.from(new Uint8Array(digest))
    .map((b) => b.toString(16).padStart(2, "0"))
    .join("");
}

function timingSafeEqual(a, b) {
  if (a.length !== b.length) return false;
  let diff = 0;
  for (let i = 0; i < a.length; i++) {
    diff |= a.charCodeAt(i) ^ b.charCodeAt(i);
  }
  return diff === 0;
}

async function readJson(request) {
  const text = await request.text();
  if (new TextEncoder().encode(text).byteLength > MAX_BODY_BYTES) {
    throw new HttpError(413, "Ukuran permintaan melebihi batas 64 KB.");
  }
  if (!text.trim()) return {};
  try {
    const parsed = JSON.parse(text);
    if (!parsed || typeof parsed !== "object" || Array.isArray(parsed)) {
      throw new Error("Invalid root");
    }
    return parsed;
  } catch {
    throw new HttpError(400, "Body JSON tidak valid.");
  }
}

class HttpError extends Error {
  constructor(status, message) {
    super(message);
    this.status = status;
  }
}

function formatMember(name, accountId) {
  const cleanName = String(name || "").trim() || "Anggota";
  return `${cleanName} (#${accountId})`;
}

function parseMemberEntry(raw) {
  const text = String(raw || "").trim();
  const match = /^(.+?)\s*\(#(\d{8})\)$/.exec(text);
  if (match) {
    return { name: match[1].trim() || "Anggota", accountId: match[2] };
  }
  if (EIGHT_DIGITS.test(text)) {
    return { name: "Anggota", accountId: text };
  }
  return null;
}

async function authenticate(request, env) {
  const accountId = (request.headers.get("x-account-id") || "").trim();
  const token = (request.headers.get("x-account-token") || "").trim();
  const rawName = (request.headers.get("x-account-name") || "").trim();
  let displayName = "Anggota";
  if (rawName) {
    try {
      displayName = decodeURIComponent(rawName).trim().slice(0, 64) || "Anggota";
    } catch {
      displayName = rawName.slice(0, 64) || "Anggota";
    }
  }

  if (!EIGHT_DIGITS.test(accountId)) {
    throw new HttpError(401, "Header X-Account-Id harus 8 digit angka.");
  }
  if (token.length < 32 || token.length > 128) {
    throw new HttpError(401, "Header X-Account-Token tidak valid.");
  }

  const tokenHash = await sha256Hex(token);
  const now = Date.now();
  const existing = await env.DB.prepare(
    "SELECT token_hash FROM accounts WHERE account_id = ?"
  )
    .bind(accountId)
    .first();

  if (!existing) {
    await env.DB.prepare(
      "INSERT OR IGNORE INTO accounts (account_id, token_hash, display_name, updated_at) VALUES (?, ?, ?, ?)"
    )
      .bind(accountId, tokenHash, displayName, now)
      .run();
    const check = await env.DB.prepare(
      "SELECT token_hash FROM accounts WHERE account_id = ?"
    )
      .bind(accountId)
      .first();
    if (!check || !timingSafeEqual(check.token_hash, tokenHash)) {
      throw new HttpError(403, "Token perangkat tidak cocok dengan ID akun ini.");
    }
  } else {
    if (!timingSafeEqual(existing.token_hash, tokenHash)) {
      throw new HttpError(403, "Token perangkat tidak cocok dengan ID akun ini.");
    }
    await env.DB.prepare(
      "UPDATE accounts SET display_name = ?, updated_at = ? WHERE account_id = ?"
    )
      .bind(displayName, now, accountId)
      .run();
  }

  return { accountId, displayName };
}

async function listMemberLabels(env, roomCode) {
  const { results } = await env.DB.prepare(
    "SELECT account_id, display_name FROM room_members WHERE room_code = ? ORDER BY joined_at ASC"
  )
    .bind(roomCode)
    .all();
  return (results || []).map((row) => formatMember(row.display_name, row.account_id));
}

async function requireMember(env, roomCode, accountId) {
  const member = await env.DB.prepare(
    "SELECT account_id FROM room_members WHERE room_code = ? AND account_id = ?"
  )
    .bind(roomCode, accountId)
    .first();
  if (!member) {
    throw new HttpError(403, "Akun ini bukan anggota Room Plan tersebut.");
  }
}

export default {
  async fetch(request, env) {
    const url = new URL(request.url);
    const path = url.pathname.replace(/\/+$/, "") || "/";

    try {
      if (request.method === "GET" && path === "/health") {
        return json({ ok: true, service: "taskflow-room-api" });
      }

      if (request.method === "POST" && path === "/rooms") {
        const caller = await authenticate(request, env);
        const body = await readJson(request);
        const roomCode = String(body.roomCode || "").trim();
        const name = String(body.name || "").trim().slice(0, 120);
        if (!EIGHT_DIGITS.test(roomCode)) {
          throw new HttpError(400, "roomCode harus 8 digit angka.");
        }
        if (!name) {
          throw new HttpError(400, "Nama Room tidak boleh kosong.");
        }
        const description = String(body.description || "").trim().slice(0, 500);
        const icon = String(body.icon || "flag").trim().slice(0, 32) || "flag";
        const colorHex = Number.isFinite(Number(body.colorHex))
          ? Math.trunc(Number(body.colorHex))
          : 4284954088;
        const now = Date.now();

        const existingRoom = await env.DB.prepare(
          "SELECT room_code, owner_account_id FROM rooms WHERE room_code = ?"
        )
          .bind(roomCode)
          .first();

        if (!existingRoom) {
          await env.DB.prepare(
            "INSERT INTO rooms (room_code, name, description, icon, color_hex, owner_account_id, created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?)"
          )
            .bind(roomCode, name, description, icon, colorHex, caller.accountId, now, now)
            .run();
        } else {
          await requireMember(env, roomCode, caller.accountId);
          await env.DB.prepare(
            "UPDATE rooms SET name = ?, description = ?, icon = ?, color_hex = ?, updated_at = ? WHERE room_code = ?"
          )
            .bind(name, description, icon, colorHex, now, roomCode)
            .run();
        }

        await env.DB.prepare(
          "INSERT OR REPLACE INTO room_members (room_code, account_id, display_name, joined_at) VALUES (?, ?, ?, ?)"
        )
          .bind(roomCode, caller.accountId, caller.displayName, now)
          .run();

        if (Array.isArray(body.members)) {
          for (const raw of body.members.slice(0, 50)) {
            const parsed = parseMemberEntry(raw);
            if (!parsed || parsed.accountId === caller.accountId) continue;
            await env.DB.prepare(
              "INSERT OR IGNORE INTO room_members (room_code, account_id, display_name, joined_at) VALUES (?, ?, ?, ?)"
            )
              .bind(roomCode, parsed.accountId, parsed.name.slice(0, 64), now)
              .run();
          }
        }

        return json({ ok: true, roomCode, members: await listMemberLabels(env, roomCode) });
      }

      const joinMatch = /^\/rooms\/(\d{8})\/join$/.exec(path);
      if (request.method === "POST" && joinMatch) {
        const caller = await authenticate(request, env);
        const roomCode = joinMatch[1];
        const room = await env.DB.prepare(
          "SELECT room_code, name, description, icon, color_hex, owner_account_id, created_at, updated_at FROM rooms WHERE room_code = ?"
        )
          .bind(roomCode)
          .first();
        if (!room) {
          throw new HttpError(404, "Room Plan tidak ditemukan di server Cloudflare.");
        }

        const existingMember = await env.DB.prepare(
          "SELECT account_id FROM room_members WHERE room_code = ? AND account_id = ?"
        )
          .bind(roomCode, caller.accountId)
          .first();
        const now = Date.now();
        await env.DB.prepare(
          "INSERT OR REPLACE INTO room_members (room_code, account_id, display_name, joined_at) VALUES (?, ?, ?, ?)"
        )
          .bind(roomCode, caller.accountId, caller.displayName, now)
          .run();

        if (!existingMember) {
          const clientId = `join_${roomCode}_${caller.accountId}_${now}`;
          await env.DB.prepare(
            "INSERT OR IGNORE INTO room_messages (client_id, room_code, sender_account_id, sender_name, body, kind, created_at) VALUES (?, ?, ?, ?, ?, ?, ?)"
          )
            .bind(
              clientId,
              roomCode,
              caller.accountId,
              caller.displayName,
              `${formatMember(caller.displayName, caller.accountId)} bergabung ke Room Plan.`,
              "SYSTEM",
              now
            )
            .run();
        }

        return json({
          room: {
            roomCode: room.room_code,
            name: room.name,
            description: room.description,
            icon: room.icon,
            colorHex: room.color_hex,
            ownerAccountId: room.owner_account_id,
            createdAt: room.created_at,
            updatedAt: room.updated_at,
          },
          members: await listMemberLabels(env, roomCode),
        });
      }

      const inviteMatch = /^\/rooms\/(\d{8})\/invite$/.exec(path);
      if (request.method === "POST" && inviteMatch) {
        const caller = await authenticate(request, env);
        const roomCode = inviteMatch[1];
        await requireMember(env, roomCode, caller.accountId);
        const body = await readJson(request);
        const inviteId = String(body.accountId || "").trim();
        const memberName = String(body.displayName || "").trim().slice(0, 64) || "Anggota";
        if (!EIGHT_DIGITS.test(inviteId)) {
          throw new HttpError(400, "ID akun yang diundang harus 8 digit angka.");
        }
        const now = Date.now();
        await env.DB.prepare(
          "INSERT OR REPLACE INTO room_members (room_code, account_id, display_name, joined_at) VALUES (?, ?, ?, ?)"
        )
          .bind(roomCode, inviteId, memberName, now)
          .run();

        const clientId = `invite_${roomCode}_${inviteId}_${now}`;
        await env.DB.prepare(
          "INSERT OR IGNORE INTO room_messages (client_id, room_code, sender_account_id, sender_name, body, kind, created_at) VALUES (?, ?, ?, ?, ?, ?, ?)"
        )
          .bind(
            clientId,
            roomCode,
            caller.accountId,
            caller.displayName,
            `${formatMember(memberName, inviteId)} diundang ke Room Plan.`,
            "SYSTEM",
            now
          )
          .run();

        return json({ members: await listMemberLabels(env, roomCode) });
      }

      const messagesMatch = /^\/rooms\/(\d{8})\/messages$/.exec(path);
      if (messagesMatch) {
        const caller = await authenticate(request, env);
        const roomCode = messagesMatch[1];
        await requireMember(env, roomCode, caller.accountId);

        if (request.method === "GET") {
          const sinceParam = Number(url.searchParams.get("since") || "0");
          const since = Number.isFinite(sinceParam) && sinceParam > 0 ? Math.trunc(sinceParam) : 0;
          const { results } = await env.DB.prepare(
            "SELECT sender_account_id, sender_name, body, kind, created_at FROM room_messages WHERE room_code = ? AND created_at > ? ORDER BY created_at ASC, id ASC LIMIT ?"
          )
            .bind(roomCode, since, MAX_MESSAGES_PER_PULL)
            .all();

          return json({
            messages: (results || []).map((row) => ({
              senderAccountId: row.sender_account_id,
              senderName: row.sender_name,
              body: row.body,
              kind: row.kind,
              createdAt: row.created_at,
            })),
            members: await listMemberLabels(env, roomCode),
          });
        }

        if (request.method === "POST") {
          const body = await readJson(request);
          const text = String(body.body || "").trim();
          if (!text) {
            throw new HttpError(400, "Isi pesan tidak boleh kosong.");
          }
          if (text.length > MAX_MESSAGE_LENGTH) {
            throw new HttpError(400, "Pesan maksimal 2000 karakter.");
          }
          const kind = body.kind === "SYSTEM" ? "SYSTEM" : "CHAT";
          const createdAt = Number.isFinite(Number(body.createdAt)) && Number(body.createdAt) > 0
            ? Math.trunc(Number(body.createdAt))
            : Date.now();
          const clientId = String(
            body.clientId || `${roomCode}_${caller.accountId}_${createdAt}_${await sha256Hex(text).then((h) => h.slice(0, 12))}`
          ).slice(0, 128);

          await env.DB.prepare(
            "INSERT OR IGNORE INTO room_messages (client_id, room_code, sender_account_id, sender_name, body, kind, created_at) VALUES (?, ?, ?, ?, ?, ?, ?)"
          )
            .bind(clientId, roomCode, caller.accountId, caller.displayName, text, kind, createdAt)
            .run();

          return json({ ok: true, createdAt });
        }
      }

      return json({ error: "Endpoint tidak ditemukan." }, 404);
    } catch (err) {
      if (err instanceof HttpError) {
        return json({ error: err.message }, err.status);
      }
      return json({ error: "Terjadi kesalahan internal server." }, 500);
    }
  },
};
