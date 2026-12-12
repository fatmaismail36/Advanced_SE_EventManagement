// Applies the software-quality refactoring to the code-aligned draw.io class diagram.
// usage: node update_uml.js <input.xml> <output.drawio> <changelog.md>
// The script only edits what the refactoring changed; every other cell is kept byte for byte.
const fs = require('fs');
const [input, output, logFile] = process.argv.slice(2);
let xml = fs.readFileSync(input, 'utf8');
const log = [];

// ------------------------------------------------------------------ cell model
const CELL_RE = /<mxCell id="([^"]+)"([^>]*?)(?:\/>|>([\s\S]*?)<\/mxCell>)/g;
function cells() {
  const out = []; let m; CELL_RE.lastIndex = 0;
  while ((m = CELL_RE.exec(xml))) {
    const a = {}; for (const x of m[2].matchAll(/(\w+)="([^"]*)"/g)) a[x[1]] = x[2];
    const g = (m[3] || '').match(/<mxGeometry ([^>]*?)\/?>/); const geo = {};
    if (g) for (const x of g[1].matchAll(/(\w+)="([^"]*)"/g)) geo[x[1]] = x[2];
    out.push({ id: m[1], ...a, geo, raw: m[0], index: m.index });
  }
  return out;
}
const esc = s => s.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');
// values in the file are HTML that is itself XML-escaped: '<' in a type is written &amp;lt;
const val = s => esc(s.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;'));
function replaceCellRaw(oldRaw, newRaw) { const i = xml.indexOf(oldRaw); if (i < 0) throw new Error('cell not found'); xml = xml.slice(0, i) + newRaw + xml.slice(i + oldRaw.length); }
function removeCell(c) { const i = xml.indexOf(c.raw); if (i < 0) return; let s = i; while (s > 0 && (xml[s - 1] === ' ')) s--; let e = i + c.raw.length; if (xml[e] === '\r') e++; if (xml[e] === '\n') e++; xml = xml.slice(0, s) + xml.slice(e); }
function setAttr(c, name, value) {
  const re = new RegExp(' ' + name + '="[^"]*"');
  const head = c.raw.match(/^<mxCell [^>]*?(\/?>)/)[0];
  const newHead = re.test(head) ? head.replace(re, ' ' + name + '="' + value + '"') : head.replace(/(\/?>)$/, ' ' + name + '="' + value + '"$1');
  const raw = c.raw.replace(head, newHead); replaceCellRaw(c.raw, raw); c.raw = raw; c[name] = value;
}
function setGeo(c, k, v) {
  const raw = c.raw.replace(new RegExp('(<mxGeometry [^>]*?)' + k + '="[^"]*"'), '$1' + k + '="' + v + '"');
  replaceCellRaw(c.raw, raw); c.raw = raw; c.geo[k] = String(v);
}
function insertBeforeRootEnd(pageId, text) {
  const start = xml.indexOf('<diagram id="' + pageId + '"'); const end = xml.indexOf('</root>', start);
  xml = xml.slice(0, end) + text + '\n      ' + xml.slice(end);
}
function pageOf(index) { const before = xml.lastIndexOf('<diagram id="', index); return xml.slice(before + 13, xml.indexOf('"', before + 13)); }
function classCells(name) {
  return cells().filter(c => /^swimlane;/.test(c.style || '') && (c.value || '').includes('&lt;b&gt;' + name + '&lt;/b&gt;'));
}
function rowsOf(cls) { return cells().filter(c => c.parent === cls.id).sort((a, b) => (+a.geo.y) - (+b.geo.y)); }

// ------------------------------------------------------------------ member edits
function editRows(className, fn, why) {
  for (const cls of classCells(className)) {
    const page = pageOf(xml.indexOf(cls.raw));
    let changed = 0;
    for (const r of rowsOf(cls)) {
      if (r.id.endsWith('_sep')) continue;
      const nv = fn(r.value || '');
      if (nv === null) { removeCell(r); changed++; continue; }
      if (nv !== r.value) { setAttr(r, 'value', nv); changed++; }
    }
    if (changed) { relayout(cls); log.push(`${page}: ${className} - ${why} (${changed} row(s))`); }
  }
}
function addRows(className, section, texts, why) {
  for (const cls of classCells(className)) {
    const page = pageOf(xml.indexOf(cls.raw));
    const rows = rowsOf(cls); const sample = rows.find(r => !r.id.endsWith('_sep'));
    const sep = rows.find(r => r.id.endsWith('_sep'));
    for (const t of texts) {
      if (rows.some(r => (r.value || '') === val(t))) continue;
      const id = cls.id + '_' + section + 'x' + Math.random().toString(36).slice(2, 7);
      const w = cls.geo.width;
      const style = sample ? sample.style : 'text;strokeColor=none;fillColor=none;align=left;verticalAlign=middle;spacingLeft=8;spacingRight=6;overflow=hidden;rotatable=0;whiteSpace=nowrap;html=1;fontSize=12;';
      // attributes go just above the separator, operations at the end
      const y = section === 'a' && sep ? (+sep.geo.y) - 0.5 : 100000;
      const cell = `<mxCell id="${id}" value="${val(t)}" style="${style}" parent="${cls.id}" vertex="1">\n          <mxGeometry y="${y}" width="${w}" height="22" as="geometry" />\n        </mxCell>`;
      xml = xml.slice(0, xml.indexOf(cls.raw) + cls.raw.length) + '\n        ' + cell + xml.slice(xml.indexOf(cls.raw) + cls.raw.length);
    }
    relayout(cls);
    log.push(`${page}: ${className} - ${why}`);
  }
}
function relayout(cls0) {
  const cls = cells().find(c => c.id === cls0.id);
  const rows = rowsOf(cls); let y = 44;
  for (const r of rows) {
    const h = r.id.endsWith('_sep') ? 8 : 22;
    if (r.geo.y === undefined) { const raw = r.raw.replace('<mxGeometry ', `<mxGeometry y="${y}" `); replaceCellRaw(r.raw, raw); r.raw = raw; }
    else setGeo(r, 'y', y);
    y += h;
  }
  setGeo(cls, 'height', y);
}

// ------------------------------------------------------------------ new classes and edges
function classXml(id, parent, x, y, stereo, name, attrs, ops, styleFrom) {
  const width = Math.max(260, Math.round(8 + 7.2 * Math.max(name.length + 6, ...attrs.map(a => a.length), ...ops.map(o => o.length))));
  const head = stereo ? `&lt;span style=&quot;font-size:12px;font-weight:normal&quot;&gt;«${stereo}»&lt;/span&gt;&lt;br&gt;&lt;b&gt;${name}&lt;/b&gt;` : `&lt;b&gt;${name}&lt;/b&gt;`;
  const rowStyle = 'text;strokeColor=none;fillColor=none;align=left;verticalAlign=middle;spacingLeft=8;spacingRight=6;overflow=hidden;rotatable=0;whiteSpace=nowrap;html=1;fontSize=12;';
  let yy = 44; const parts = [];
  attrs.forEach((a, i) => { parts.push(`<mxCell id="${id}_a${i}" value="${val(a)}" style="${rowStyle}" parent="${id}" vertex="1">\n          <mxGeometry y="${yy}" width="${width}" height="22" as="geometry" />\n        </mxCell>`); yy += 22; });
  parts.push(`<mxCell id="${id}_sep" value="" style="line;strokeWidth=1;fillColor=none;strokeColor=#333333;align=left;verticalAlign=middle;spacingTop=-1;spacingLeft=3;spacingRight=3;rotatable=0;labelPosition=right;points=[];portConstraint=eastwest;" parent="${id}" vertex="1">\n          <mxGeometry y="${yy}" width="${width}" height="8" as="geometry" />\n        </mxCell>`); yy += 8;
  ops.forEach((o, i) => { parts.push(`<mxCell id="${id}_o${i}" value="${val(o)}" style="${rowStyle}" parent="${id}" vertex="1">\n          <mxGeometry y="${yy}" width="${width}" height="22" as="geometry" />\n        </mxCell>`); yy += 22; });
  const fill = stereo === 'interface' ? '#E8E8DC' : '#DCE6F2';
  const style = (styleFrom || 'swimlane;fontStyle=0;align=center;verticalAlign=middle;childLayout=stackLayout;horizontal=1;startSize=44;horizontalStack=0;resizeParent=1;resizeParentMax=0;resizeLast=0;collapsible=0;marginBottom=0;html=1;whiteSpace=wrap;fontSize=14;swimlaneFillColor=#FFFFFF;strokeColor=#333333;strokeWidth=1.3;').replace(/fillColor=#[0-9A-Fa-f]{6};/, '') + 'fillColor=' + fill + ';';
  return { width, height: yy, xml: `<mxCell id="${id}" value="${head}" style="${style}" parent="${parent}" vertex="1">\n          <mxGeometry x="${x}" y="${y}" width="${width}" height="${yy}" as="geometry" />\n        </mxCell>\n        ` + parts.join('\n        ') };
}
const EDGE_BASE = 'html=1;rounded=0;endSize=12;startSize=12;strokeColor=#333333;strokeWidth=1.2;fontSize=11;';
const EDGE = {
  realize: EDGE_BASE + 'dashed=1;dashPattern=7 4;endArrow=block;endFill=0;endSize=16;startArrow=none;',
  assoc: EDGE_BASE + 'endArrow=open;endFill=0;startArrow=none;',
  depend: EDGE_BASE + 'dashed=1;dashPattern=4 4;endArrow=open;endFill=0;startArrow=none;',
  compose: EDGE_BASE + 'endArrow=open;endFill=0;startArrow=diamondThin;startFill=1;startSize=16;',
};
function edgeXml(id, layer, src, tgt, kind, label) {
  return `<mxCell id="${id}" value="${label ? val(label) : ''}" style="${EDGE[kind]}" parent="${layer}" edge="1" source="${src}" target="${tgt}">\n          <mxGeometry relative="1" as="geometry" />\n        </mxCell>`;
}
function retarget(edgeId, newTarget, why) {
  const e = cells().find(c => c.id === edgeId); if (!e) { log.push('WARN edge ' + edgeId + ' not found'); return; }
  const oldT = e.target;
  setAttr(e, 'target', newTarget);
  const s = e.style.replace(/entry[XY]=[^;]*;|entryD[xy]=[^;]*;|entryPerimeter=[^;]*;|exit[XY]=[^;]*;|exitD[xy]=[^;]*;|exitPerimeter=[^;]*;/g, '');
  setAttr(e, 'style', s);
  const raw = e.raw.replace(/<mxGeometry[\s\S]*?(<\/mxGeometry>|\/>)/, '<mxGeometry relative="1" as="geometry" />'); replaceCellRaw(e.raw, raw); e.raw = raw;
  log.push(`${pageOf(xml.indexOf(e.raw))}: dependency ${e.source.replace(/^\w+?_cls_/, '')} -> ${oldT.replace(/^\w+?_cls_/, '')} now targets ${newTarget.replace(/^\w+?_cls_/, '')} (${why})`);
}
function findEdge(page, srcName, tgtName) {
  return cells().filter(c => c.edge === '1' && c.source === page + '_cls_' + srcName && c.target === page + '_cls_' + tgtName)[0];
}
// place new boxes in a free strip at the bottom of a folder and grow the folder
function placeInFolder(folderId, boxes, layer, page) {
  const all = cells(); const folder = all.find(c => c.id === folderId);
  const kids = all.filter(c => c.parent === folderId && c.geo && c.geo.y !== undefined && c.vertex === '1');
  let maxY = 0; for (const k of kids) maxY = Math.max(maxY, (+k.geo.y) + (+k.geo.height || 0));
  let x = 80, y = maxY + 160, rowH = 0; const fw = +folder.geo.width; let out = '';
  for (const b of boxes) {
    const built = classXml(b.id, folderId, 0, 0, b.stereo, b.name, b.attrs, b.ops);
    if (x + built.width > fw - 40) { x = 80; y += rowH + 120; rowH = 0; }
    out += classXml(b.id, folderId, x, y, b.stereo, b.name, b.attrs, b.ops).xml + '\n        ';
    x += built.width + 140; rowH = Math.max(rowH, built.height);
  }
  const needed = y + rowH + 100;
  if (needed > +folder.geo.height) { setGeo(folder, 'height', needed); }
  insertBeforeRootEnd(page, out.trimEnd());
  log.push(`${page}: added ${boxes.map(b => (b.stereo ? '«' + b.stereo + '» ' : '') + b.name).join(', ')} in ${(folder.value || folderId).replace(/&[^;]+;/g, '')}`);
}

// ================================================================== the changes
const T = {
  inv: { name: 'EventTicketInventory', stereo: 'interface', attrs: [], ops: ['+ getTicketTypes(eventId: String): List<TicketType>', '+ validateTotalCapacity(eventId: String, eventCapacity: int): boolean', '+ getAvailableQuantity(ticketTypeId: String): int'] },
  can: { name: 'EventBookingCanceller', stereo: 'interface', attrs: [], ops: ['+ cancelEventBookings(eventId: String, reason: String): int'] },
  rel: { name: 'EventResourceReleaser', stereo: 'interface', attrs: [], ops: ['+ releaseEventResources(eventId: String): Boolean'] },
  dir: { name: 'EventAttendeeDirectory', stereo: 'interface', attrs: [], ops: ['+ getEventAttendeeIds(eventId: String): List<String>', '+ getAffectedAttendeeIds(eventId: String): List<String>', '+ getBookingAttendeeId(bookingId: String): String', '+ getInvitationRecipient(invitationId: String): String'] },
  ref: { name: 'RefundGateway', stereo: 'interface', attrs: ['+ REFUND_FAILED: String = "FAILED" {readOnly}'], ops: ['+ findSuccessfulPaymentId(bookingId: String): String', '+ getRefundableAmount(paymentId: String): float', '+ requestRefund(paymentId: String, amount: float, reason: String): String', '+ getRefundStatus(refundId: String): String'] },
  gw: { name: 'SimulatedPaymentGateway', stereo: null, attrs: ['- secret: String {readOnly}', '- ledger: ArrayList<KeyValuePair<String, String[]>> {readOnly}'], ops: ['~ SimulatedPaymentGateway()', '~ charge(reference: String, bookingId: String, amount: float): void', '~ query(reference: String): String', '~ refund(reference: String, amount: float): String', '~ signedCallback(reference: String): ArrayList<KeyValuePair<String, String>>', '~ verifySignature(payload: ArrayList<KeyValuePair<String, String>>, signature: String): boolean', '- sign(reference: String, bookingId: String, amount: String, status: String): String', '- resolveSecret(): String {static}'] },
  exp: { name: 'AuditLogExporter', stereo: null, attrs: [], ops: ['~ export(entries: List<ArrayList<KeyValuePair<String, String>>>, format: String): String {static}', '~ escapeCsv(value: String): String {static}'] },
  map: { name: 'CheckInDocumentMapper', stereo: null, attrs: [], ops: ['~ encodeTime(time: LocalDateTime): String {static}', '~ decodeTime(time: String): LocalDateTime {static}', '~ toDocument(record: CheckInRecord): Document {static}', '~ fromDocument(doc: Document): CheckInRecord {static}', '~ decisionFromDocument(doc: Document): ReconciliationDecision {static}'] },
  dev: { name: 'OfflineCheckInDevice', stereo: null, attrs: ['- client: MongoClient {readOnly}', '- manager: OfflineSyncManager {readOnly}'], ops: ['+ OfflineCheckInDevice(config: DatabaseConfig, deviceId: String)', '+ getManager(): OfflineSyncManager', '+ close(): void'] },
  names: { name: 'RemoteServiceNames', stereo: null, attrs: ['+ CHECK_IN_SERVICE: String {readOnly}', '+ PAYMENT_SERVICE: String {readOnly}', '+ AUTHENTICATION_SERVICE: String {readOnly}', '+ HEALTH_SERVICE: String {readOnly}', '+ ADMINISTRATION_SERVICE: String {readOnly}', '+ EVENT_OPERATIONS_SERVICE: String {readOnly}', '+ BOOKING_SERVICE: String {readOnly}', '+ COMMERCE_SERVICE: String {readOnly}'], ops: [] },
};
const withId = (page, t) => ({ ...t, id: page + '_cls_' + t.name });

// ---- 1. member and visibility changes (every page that shows the class)
editRows('SuspiciousScanHandler', v => v.replace(/^# nextHandler:/, '- nextHandler:'), 'nextHandler is now private (only setNext links handlers)');
editRows('EventManager', v => v.replace(/: ResourceAllocator\b/g, ': EventResourceReleaser').replace(/: TicketInventoryManager\b/g, ': EventTicketInventory').replace(/: CancellationManager\b/g, ': EventBookingCanceller'), 'depends on event-owned interfaces instead of booking/staff managers');
editRows('EventCatalog', v => v.replace(/: TicketInventoryManager\b/g, ': EventTicketInventory'), 'depends on EventTicketInventory');
editRows('NotificationService', v => v.replace(/: BookingHistoryService\b/g, ': EventAttendeeDirectory'), 'depends on EventAttendeeDirectory');
editRows('CancellationManager', v => v.replace(/: PaymentProcessor\b/g, ': RefundGateway'), 'refunds through RefundGateway');
const ppRemoved = /gatewaySecret|simulatedGatewayLedger|resolveGatewaySecret|simulatedGateway(Charge|Query|Refund)|verifyGatewaySignature|^- sign\(|GATEWAY_UNKNOWN|SIMULATED_PENDING_MILLIS|TEST_ONLY_SECRET|MIN_SECRET_LENGTH/;
editRows('PaymentProcessor', v => ppRemoved.test(v) ? null : v, 'simulated-gateway members moved to SimulatedPaymentGateway');
addRows('PaymentProcessor', 'a', ['- gateway: SimulatedPaymentGateway {readOnly}'], 'added gateway attribute');
addRows('PaymentProcessor', 'o', ['+ findSuccessfulPaymentId(bookingId: String): String'], 'added RefundGateway operation');
editRows('AuditLogService', v => /escapeCsv\(/.test(v) ? null : v, 'escapeCsv moved to AuditLogExporter');
addRows('AuditLogService', 'o', ['- entriesWith(key: String, value: String): List<ArrayList<KeyValuePair<String, String>>>'], 'added indexed look-up helper');
editRows('CheckInManager', v => /(encodeTime|decodeTime|toDocument|fromDocument|decisionFromDocument)\(/.test(v) ? null : v, 'document mapping moved to CheckInDocumentMapper');
editRows('KeyValuePair', v => v.replace(/pairs: ArrayList&amp;lt;KeyValuePair/g, 'pairs: List&amp;lt;KeyValuePair'), 'look-up helpers accept List (null-safe)');
addRows('AuditLogRepository', 'o', ['+ findByField(key: String, value: String): ArrayList<ArrayList<KeyValuePair<String, String>>>'], 'added filtered, indexed query');
for (const c of classCells('DatabaseInitializer')) { setAttr(c, 'value', c.value + '&lt;br&gt;&lt;span style=&quot;font-size:11px;font-weight:normal&quot;&gt;(moved to package auth)&lt;/span&gt;'); log.push(`${pageOf(xml.indexOf(c.raw))}: DatabaseInitializer - moved from db to auth (breaks the db <-> auth cycle)`); }

// ---- 2. deleted class: InProcessEndpoints
for (const c of classCells('InProcessEndpoints')) {
  const page = pageOf(xml.indexOf(c.raw));
  for (const e of cells().filter(e => e.edge === '1' && (e.source === c.id || e.target === c.id))) { for (const l of cells().filter(l => l.parent === e.id)) removeCell(l); removeCell(cells().find(x => x.id === e.id)); }
  for (const r of rowsOf(c)) removeCell(r);
  removeCell(cells().find(x => x.id === c.id));
  log.push(`${page}: removed InProcessEndpoints (unused in-process test mode deleted) and its relationships`);
}

// ---- 3. page 1: new interfaces/classes and relationships
const P1 = 'm';
placeInFolder('m_pkg_P2', [withId(P1, T.inv), withId(P1, T.can), withId(P1, T.rel), withId(P1, T.dir)], 'm_1', 'm_page');
placeInFolder('m_pkg_P3', [withId(P1, T.ref)], 'm_1', 'm_page');
placeInFolder('m_pkg_P4', [withId(P1, T.gw)], 'm_1', 'm_page');
placeInFolder('m_pkg_P6', [withId(P1, T.map), withId(P1, T.dev)], 'm_1', 'm_page');
placeInFolder('m_pkg_P7', [withId(P1, T.exp)], 'm_1', 'm_page');
placeInFolder('m_pkg_P8', [withId(P1, T.names)], 'm_1', 'm_page');
retarget('m_rel_14', 'm_cls_EventTicketInventory', 'Dependency Inversion');
retarget('m_rel_15', 'm_cls_EventResourceReleaser', 'Dependency Inversion');
retarget('m_rel_16', 'm_cls_EventBookingCanceller', 'Dependency Inversion');
retarget('m_rel_18', 'm_cls_EventTicketInventory', 'Dependency Inversion');
retarget('m_rel_19', 'm_cls_EventAttendeeDirectory', 'Dependency Inversion');
retarget('m_rel_53', 'm_cls_RefundGateway', 'Dependency Inversion');
const newEdges = [
  ['m_rel_r1', 'm_cls_TicketInventoryManager', 'm_cls_EventTicketInventory', 'realize'],
  ['m_rel_r2', 'm_cls_CancellationManager', 'm_cls_EventBookingCanceller', 'realize'],
  ['m_rel_r3', 'm_cls_ResourceAllocator', 'm_cls_EventResourceReleaser', 'realize'],
  ['m_rel_r4', 'm_cls_BookingHistoryService', 'm_cls_EventAttendeeDirectory', 'realize'],
  ['m_rel_r5', 'm_cls_PaymentProcessor', 'm_cls_RefundGateway', 'realize'],
  ['m_rel_r6', 'm_cls_PaymentProcessor', 'm_cls_SimulatedPaymentGateway', 'compose', '1'],
  ['m_rel_r7', 'm_cls_AuditLogService', 'm_cls_AuditLogExporter', 'depend', '«use»'],
  ['m_rel_r8', 'm_cls_CheckInManager', 'm_cls_CheckInDocumentMapper', 'depend', '«use»'],
  ['m_rel_r9', 'm_cls_OfflineCheckInDevice', 'm_cls_OfflineSyncManager', 'compose', '1'],
];
const have = new Set(cells().map(c => c.id));
let ex = '';
for (const [id, s, t, k, l] of newEdges) { if (!have.has(s) || !have.has(t)) { log.push('WARN skipped edge ' + id + ' (' + s + ' -> ' + t + ')'); continue; } ex += edgeXml(id, 'm_1', s, t, k, l) + '\n        '; log.push(`m_page: added ${k} ${s.replace('m_cls_', '')} -> ${t.replace('m_cls_', '')}`); }
insertBeforeRootEnd('m_page', ex.trimEnd());

// ---- 4. pattern pages
// Observer (p3): EventManager -> CancellationManager and NotificationService -> BookingHistoryService become interfaces
function addBoxNear(page, layer, anchorName, t, dx, dy) {
  const a = cells().find(c => c.id === page + '_cls_' + anchorName); if (!a) return false;
  const b = classXml(page + '_cls_' + t.name, a.parent, Math.round(+a.geo.x + dx), Math.round(+a.geo.y + dy), t.stereo, t.name, t.attrs, t.ops);
  insertBeforeRootEnd(page + '_page', b.xml); log.push(`${page}_page: added ${(t.stereo ? '«' + t.stereo + '» ' : '') + t.name}`); return true;
}
function pageBottom(page) { const ids = cells().filter(c => c.id.startsWith(page + '_cls_') && /^swimlane/.test(c.style || '')); let m = 0, minX = 1e9; for (const c of ids) { m = Math.max(m, +c.geo.y + +c.geo.height); minX = Math.min(minX, +c.geo.x); } return { y: m, x: minX }; }
{
  const pb = pageBottom('p3');
  const e1 = findEdge('p3', 'EventManager', 'CancellationManager'), e2 = findEdge('p3', 'NotificationService', 'BookingHistoryService');
  const anchor = cells().find(c => c.id === 'p3_cls_EventManager');
  if (anchor) {
    insertBeforeRootEnd('p3_page', classXml('p3_cls_EventBookingCanceller', anchor.parent, pb.x, pb.y + 200, 'interface', T.can.name, T.can.attrs, T.can.ops).xml);
    insertBeforeRootEnd('p3_page', classXml('p3_cls_EventAttendeeDirectory', anchor.parent, pb.x + 900, pb.y + 200, 'interface', T.dir.name, T.dir.attrs, T.dir.ops).xml);
    log.push('p3_page: added «interface» EventBookingCanceller, «interface» EventAttendeeDirectory');
    if (e1) retarget(e1.id, 'p3_cls_EventBookingCanceller', 'Dependency Inversion');
    if (e2) retarget(e2.id, 'p3_cls_EventAttendeeDirectory', 'Dependency Inversion');
    insertBeforeRootEnd('p3_page', edgeXml('p3_rel_r1', anchor.parent === 'p3_1' ? 'p3_1' : anchor.parent, 'p3_cls_CancellationManager', 'p3_cls_EventBookingCanceller', 'realize') + '\n        ' + edgeXml('p3_rel_r2', anchor.parent, 'p3_cls_BookingHistoryService', 'p3_cls_EventAttendeeDirectory', 'realize'));
    log.push('p3_page: added realizations CancellationManager -> EventBookingCanceller, BookingHistoryService -> EventAttendeeDirectory');
  }
}
// Remote Adapter (p8): PaymentProcessor owns the SimulatedPaymentGateway
{
  const pp = cells().find(c => c.id === 'p8_cls_PaymentProcessor');
  if (pp) {
    const pb = pageBottom('p8');
    insertBeforeRootEnd('p8_page', classXml('p8_cls_SimulatedPaymentGateway', pp.parent, +pp.geo.x, pb.y + 200, null, T.gw.name, T.gw.attrs, T.gw.ops).xml + '\n        ' + edgeXml('p8_rel_r1', pp.parent, 'p8_cls_PaymentProcessor', 'p8_cls_SimulatedPaymentGateway', 'compose', '1'));
    log.push('p8_page: added SimulatedPaymentGateway and composition from PaymentProcessor');
  }
}

fs.writeFileSync(output, xml);
fs.writeFileSync(logFile, log.map(l => '- ' + l).join('\n') + '\n');
console.log(log.length + ' changes; written ' + output);
