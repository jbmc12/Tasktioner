// Stand-in for the Spring Boot API, for testing the frontend without Java/MariaDB.
// Same URLs, JSON shapes and status codes as the real backend. Data lives in memory.
// Run:  node tools/mock-api/server.mjs   (listens on http://localhost:8080)
import { createServer } from 'node:http';
import { randomBytes } from 'node:crypto';

const PORT = Number(process.env.PORT ?? 8080);
const ALLOWED_ORIGINS = ['http://localhost:4200', 'http://localhost:8081'];
const TOKEN_HOURS = 8;
const tokens = new Map(); // token -> { userId, expiresAt }

let nextId = 1;
const users = [];
const categories = [];
const tasks = [];

const iso = (date) => date.toISOString().slice(0, 10);
const todayIso = () => iso(new Date());
const plusDays = (days) => iso(new Date(Date.now() + days * 86400000));

function seed() {
  const demo = { id: nextId++, username: 'demo', email: 'demo@tasktioner.local', password: 'demo1234', avatar: 'fox', theme: 'SYSTEM', fontSize: 'MEDIUM', createdAt: new Date().toISOString() };
  users.push(demo);
  const cat = (name, image) => { const c = { id: nextId++, name, image, ownerId: demo.id }; categories.push(c); return c; };
  const study = cat('Study', 'study'), home = cat('Home', 'home'), work = cat('Work', 'work'), money = cat('Money', 'money');
  const task = (title, description, dueDate, done, cats) =>
    tasks.push({ id: nextId++, title, description, dueDate, done, createdAt: new Date().toISOString(), ownerId: demo.id, categoryIds: cats.map((c) => c.id) });
  task('PGL - finish MiTarjetaPersonal', 'Card layout with strings.xml and colors.xml.', plusDays(-2), false, [study]);
  task('Buy printer ink', null, plusDays(-1), false, [home, money]);
  task('AED - Maven setup notes', 'POM, standard folders, the build lifecycle phases.', plusDays(2), false, [study]);
  task('Pay the internet bill', null, plusDays(5), false, [home, money]);
  task('Review the SSG revision sheet', null, plusDays(8), false, [study]);
  task('Send CV to the placement company', 'Attach the PDF version.', null, false, [work]);
  task('Clean the fridge', null, plusDays(-3), true, [home]);
}
seed();

// ------------------------------------------------------------------ helpers --
const problem = (status, detail, errors) => ({ status, body: { type: 'about:blank', title: STATUS_TEXT[status], status, detail, ...(errors ? { errors } : {}) } });
const STATUS_TEXT = { 400: 'Bad Request', 401: 'Unauthorized', 404: 'Not Found', 409: 'Conflict', 500: 'Internal Server Error' };
const profileOf = (u) => ({ id: u.id, username: u.username, email: u.email, avatar: u.avatar, theme: u.theme, fontSize: u.fontSize, createdAt: u.createdAt });
const isOverdue = (t) => !t.done && t.dueDate !== null && t.dueDate < todayIso();
const taskOut = (t) => ({
  id: t.id, title: t.title, description: t.description, dueDate: t.dueDate, done: t.done, overdue: isOverdue(t), createdAt: t.createdAt,
  categories: t.categoryIds.map((id) => categories.find((c) => c.id === id)).filter(Boolean)
    .sort((a, b) => a.name.localeCompare(b.name)).map(({ id, name, image }) => ({ id, name, image })),
});
const categoryOut = (c) => ({ id: c.id, name: c.name, image: c.image, taskCount: tasks.filter((t) => t.categoryIds.includes(c.id)).length });

function issueToken(user) {
  const token = randomBytes(24).toString('base64url');
  const expiresAt = new Date(Date.now() + TOKEN_HOURS * 3600000).toISOString();
  tokens.set(token, { userId: user.id, expiresAt });
  return { token, expiresAt, user: profileOf(user) };
}

function currentUser(req) {
  const header = req.headers.authorization ?? '';
  const session = tokens.get(header.replace(/^Bearer /, ''));
  if (!session || Date.parse(session.expiresAt) <= Date.now()) return null;
  return users.find((u) => u.id === session.userId) ?? null;
}

const IMAGES = /^(study|home|work|health|shopping|travel|money|other)$/;
const AVATARS = /^(fox|owl|cat|frog|panda|robot)$/;

function validateTask(body) {
  const errors = {};
  if (!body.title || !String(body.title).trim()) errors.title = 'Title is required.';
  else if (String(body.title).length > 120) errors.title = 'Title must be at most 120 characters.';
  if (body.description && String(body.description).length > 1000) errors.description = 'Description must be at most 1000 characters.';
  if (body.dueDate && !/^\d{4}-\d{2}-\d{2}$/.test(body.dueDate)) return { invalidFormat: true };
  if ((body.categoryIds ?? []).length > 5) errors.categoryIds = 'Choose at most 5 categories.';
  return { errors };
}

// ------------------------------------------------------------------- routes --
function handle(method, path, query, body, req) {
  if (method === 'POST' && path === '/api/auth/register') {
    const errors = {};
    if (!body.username || body.username.length < 3 || body.username.length > 50) errors.username = 'Username must be 3 to 50 characters.';
    else if (!/^[A-Za-z0-9_.-]+$/.test(body.username)) errors.username = 'Use only letters, numbers, dots, dashes and underscores.';
    if (!body.email || !/^[^@\s]+@[^@\s]+$/.test(body.email)) errors.email = 'Enter a valid email address.';
    if (!body.password || body.password.length < 8 || body.password.length > 72) errors.password = 'Password must be 8 to 72 characters.';
    if (Object.keys(errors).length) return problem(400, 'Some fields need fixing.', errors);
    const username = body.username.trim();
    if (users.some((u) => u.username.toLowerCase() === username.toLowerCase())) return problem(409, `The username "${username}" is already taken.`);
    if (users.some((u) => u.email === body.email.trim().toLowerCase())) return problem(409, 'An account with this email already exists.');
    const user = { id: nextId++, username, email: body.email.trim().toLowerCase(), password: body.password, avatar: 'fox', theme: 'SYSTEM', fontSize: 'MEDIUM', createdAt: new Date().toISOString() };
    users.push(user);
    return { status: 201, body: issueToken(user) };
  }
  if (method === 'POST' && path === '/api/auth/login') {
    if (!body.username || !body.password) return problem(400, 'Some fields need fixing.', { username: 'Username is required.' });
    const user = users.find((u) => u.username.toLowerCase() === body.username.trim().toLowerCase() && u.password === body.password);
    return user ? { status: 200, body: issueToken(user) } : problem(401, 'Wrong username or password.');
  }

  const user = currentUser(req);
  if (!user) return { status: 401, body: null };

  if (method === 'GET' && path === '/api/profile') return { status: 200, body: profileOf(user) };
  if (method === 'PUT' && path === '/api/profile/preferences') {
    if (!AVATARS.test(body.avatar ?? '')) return problem(400, 'Some fields need fixing.', { avatar: 'Unknown avatar.' });
    Object.assign(user, { avatar: body.avatar, theme: body.theme, fontSize: body.fontSize });
    return { status: 200, body: profileOf(user) };
  }
  if (method === 'DELETE' && path === '/api/profile') {
    // Same rules as AccountDeletionService: password again, then tasks -> categories -> user
    if (!body.password) return problem(400, 'Some fields need fixing.', { password: 'Enter your password to confirm.' });
    if (body.password !== user.password) return problem(400, "That password isn't right.", { password: "That password isn't right." });
    const keep = (list, owned) => list.splice(0, list.length, ...list.filter((item) => !owned(item)));
    keep(tasks, (t) => t.ownerId === user.id);
    keep(categories, (c) => c.ownerId === user.id);
    users.splice(users.indexOf(user), 1);
    for (const [token, session] of tokens) if (session.userId === user.id) tokens.delete(token);
    return { status: 204, body: null };
  }

  if (path === '/api/categories' && method === 'GET') {
    return { status: 200, body: categories.filter((c) => c.ownerId === user.id).sort((a, b) => a.name.localeCompare(b.name)).map(categoryOut) };
  }
  if (path === '/api/categories' && method === 'POST') {
    const name = (body.name ?? '').trim();
    if (!name) return problem(400, 'Some fields need fixing.', { name: 'Name is required.' });
    if (!IMAGES.test(body.image ?? '')) return problem(400, 'Some fields need fixing.', { image: 'Unknown image.' });
    if (categories.some((c) => c.ownerId === user.id && c.name.toLowerCase() === name.toLowerCase())) return problem(409, `You already have a category called "${name}".`);
    const c = { id: nextId++, name, image: body.image, ownerId: user.id };
    categories.push(c);
    return { status: 201, body: categoryOut(c) };
  }
  const catMatch = path.match(/^\/api\/categories\/(\d+)$/);
  if (catMatch) {
    const c = categories.find((x) => x.id === Number(catMatch[1]) && x.ownerId === user.id);
    if (!c) return problem(404, "That category doesn't exist.");
    if (method === 'PUT') {
      const name = (body.name ?? '').trim();
      if (!name) return problem(400, 'Some fields need fixing.', { name: 'Name is required.' });
      if (name.toLowerCase() !== c.name.toLowerCase() && categories.some((x) => x.ownerId === user.id && x.name.toLowerCase() === name.toLowerCase())) return problem(409, `You already have a category called "${name}".`);
      Object.assign(c, { name, image: body.image });
      return { status: 200, body: categoryOut(c) };
    }
    if (method === 'DELETE') {
      tasks.forEach((t) => (t.categoryIds = t.categoryIds.filter((id) => id !== c.id)));
      categories.splice(categories.indexOf(c), 1);
      return { status: 204, body: null };
    }
  }

  if (path === '/api/tasks' && method === 'GET') {
    const status = query.get('status') ?? 'ALL';
    if (!['ALL', 'PENDING', 'OVERDUE', 'DONE'].includes(status)) return problem(400, 'The request has an invalid format.');
    const text = (query.get('q') ?? '').trim().toLowerCase();
    const categoryId = query.get('categoryId') ? Number(query.get('categoryId')) : null;
    const list = tasks
      .filter((t) => t.ownerId === user.id)
      .filter((t) => !text || t.title.toLowerCase().includes(text))
      .filter((t) => categoryId === null || t.categoryIds.includes(categoryId))
      .filter((t) => status === 'ALL' || (status === 'DONE' ? t.done : status === 'PENDING' ? !t.done : isOverdue(t)))
      .sort((a, b) => (a.done - b.done) || ((a.dueDate ?? '9999') < (b.dueDate ?? '9999') ? -1 : (a.dueDate ?? '9999') > (b.dueDate ?? '9999') ? 1 : b.id - a.id));
    return { status: 200, body: list.map(taskOut) };
  }
  if (path === '/api/tasks' && method === 'POST') {
    const check = validateTask(body);
    if (check.invalidFormat) return problem(400, 'The request has an invalid format.');
    if (Object.keys(check.errors).length) return problem(400, 'Some fields need fixing.', check.errors);
    const ids = body.categoryIds ?? [];
    if (!ids.every((id) => categories.some((c) => c.id === id && c.ownerId === user.id))) return problem(404, 'One of the chosen categories no longer exists.');
    const t = { id: nextId++, title: body.title.trim(), description: body.description?.trim() || null, dueDate: body.dueDate || null, done: !!body.done, createdAt: new Date().toISOString(), ownerId: user.id, categoryIds: [...new Set(ids)] };
    tasks.push(t);
    return { status: 201, body: taskOut(t) };
  }
  const taskMatch = path.match(/^\/api\/tasks\/(\d+)(\/done)?$/);
  if (taskMatch) {
    const t = tasks.find((x) => x.id === Number(taskMatch[1]) && x.ownerId === user.id);
    if (!t) return problem(404, "That task doesn't exist or was deleted.");
    if (taskMatch[2] && method === 'PATCH') {
      if (typeof body.done !== 'boolean') return problem(400, 'Some fields need fixing.', { done: 'Say whether the task is done.' });
      t.done = body.done;
      return { status: 200, body: taskOut(t) };
    }
    if (!taskMatch[2] && method === 'GET') return { status: 200, body: taskOut(t) };
    if (!taskMatch[2] && method === 'PUT') {
      const check = validateTask(body);
      if (check.invalidFormat) return problem(400, 'The request has an invalid format.');
      if (Object.keys(check.errors).length) return problem(400, 'Some fields need fixing.', check.errors);
      Object.assign(t, { title: body.title.trim(), description: body.description?.trim() || null, dueDate: body.dueDate || null, done: !!body.done, categoryIds: [...new Set(body.categoryIds ?? [])] });
      return { status: 200, body: taskOut(t) };
    }
    if (!taskMatch[2] && method === 'DELETE') {
      tasks.splice(tasks.indexOf(t), 1);
      return { status: 204, body: null };
    }
  }
  return problem(404, 'No endpoint ' + method + ' ' + path);
}

createServer((req, res) => {
  const origin = req.headers.origin;
  if (ALLOWED_ORIGINS.includes(origin)) {
    res.setHeader('Access-Control-Allow-Origin', origin);
    res.setHeader('Vary', 'Origin');
    res.setHeader('Access-Control-Allow-Methods', 'GET,POST,PUT,PATCH,DELETE,OPTIONS');
    res.setHeader('Access-Control-Allow-Headers', 'Authorization, Content-Type');
  }
  if (req.method === 'OPTIONS') return res.writeHead(204).end();
  let raw = '';
  req.on('data', (chunk) => (raw += chunk));
  req.on('end', () => {
    const url = new URL(req.url, `http://localhost:${PORT}`);
    let body = {};
    try { body = raw ? JSON.parse(raw) : {}; } catch { const p = problem(400, 'The request has an invalid format.'); return send(res, p.status, p.body); }
    const delay = Number(process.env.DELAY_MS ?? 0);
    setTimeout(() => {
      const result = handle(req.method, url.pathname, url.searchParams, body, req);
      send(res, result.status, result.body);
    }, delay);
  });
}).listen(PORT, () => console.log(`Mock Tasktioner API on http://localhost:${PORT}/api  (demo / demo1234)`));

function send(res, status, body) {
  if (body === null) return res.writeHead(status).end();
  res.writeHead(status, { 'Content-Type': status >= 400 ? 'application/problem+json' : 'application/json' });
  res.end(JSON.stringify(body));
}
