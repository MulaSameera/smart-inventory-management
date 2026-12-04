let productModal, stockModal, categoryChart;
let currentProducts = [];

document.addEventListener('DOMContentLoaded', async () => {
  productModal = new bootstrap.Modal(document.getElementById('productModal'));
  stockModal = new bootstrap.Modal(document.getElementById('stockModal'));
  document.getElementById('todayLabel').textContent = new Date().toLocaleDateString(undefined, {weekday:'short', year:'numeric', month:'short', day:'numeric'});
  try {
    const me = await api('/api/auth/me');
    document.getElementById('adminName').textContent = me.username;
  } catch { window.location.href = '/login.html'; return; }

  document.querySelectorAll('[data-view]').forEach(link => link.addEventListener('click', e => {
    e.preventDefault(); showView(link.dataset.view);
  }));
  document.getElementById('logoutBtn').addEventListener('click', logout);
  document.getElementById('addProductBtn').addEventListener('click', () => openProductModal());
  document.getElementById('quickAddBtn').addEventListener('click', () => openProductModal());
  document.getElementById('productForm').addEventListener('submit', saveProduct);
  document.getElementById('stockForm').addEventListener('submit', saveStock);
  document.getElementById('searchInput').addEventListener('input', debounce(loadProducts, 250));
  await refreshAll();
});

async function api(url, options = {}) {
  const response = await fetch(url, {credentials:'same-origin', ...options, headers:{'Content-Type':'application/json', ...(options.headers || {})}});
  const data = response.status === 204 ? null : await response.json().catch(() => ({}));
  if (response.status === 401) { window.location.href = '/login.html'; throw new Error('Session expired'); }
  if (!response.ok) throw new Error(data?.message || 'Request failed');
  return data;
}
function showNotice(message, type='success') {
  const box = document.getElementById('notice');
  box.className = `alert alert-${type}`;
  box.textContent = message;
  window.setTimeout(() => box.classList.add('d-none'), 3500);
}
function showView(name) {
  document.querySelectorAll('.view').forEach(v => v.classList.add('d-none'));
  document.getElementById(`${name}View`).classList.remove('d-none');
  document.querySelectorAll('.sidebar .nav-link').forEach(a => a.classList.toggle('active', a.dataset.view === name));
  document.getElementById('pageTitle').textContent = ({dashboard:'Dashboard',products:'Products',transactions:'Stock History',alerts:'Low-stock Alerts'})[name];
  if (name === 'products') loadProducts();
  if (name === 'transactions') loadTransactions();
  if (name === 'alerts') loadAlerts();
}
async function refreshAll() {
  await Promise.all([loadDashboard(), loadProducts()]);
}
async function loadDashboard() {
  const [stats, products, alerts] = await Promise.all([api('/api/dashboard'), api('/api/products'), api('/api/products/low-stock')]);
  document.getElementById('totalProducts').textContent = stats.totalProducts;
  document.getElementById('totalQuantity').textContent = Number(stats.totalStockQuantity).toLocaleString();
  document.getElementById('lowStockCount').textContent = stats.lowStockProducts;
  document.getElementById('inventoryValue').textContent = Number(stats.totalInventoryValue).toLocaleString('en-IN', {style:'currency', currency:'INR', maximumFractionDigits:0});
  const recent = [...products].sort((a,b) => new Date(b.updatedAt)-new Date(a.updatedAt)).slice(0,5);
  document.getElementById('recentProducts').innerHTML = recent.length ? recent.map(p => `<tr><td><span class="product-name">${esc(p.name)}</span><span class="subtext">#${p.id}</span></td><td>${esc(p.category)}</td><td>${money(p.price)}</td><td>${p.quantity}</td><td>${status(p)}</td></tr>`).join('') : emptyRow(5, 'No products added yet.');
  document.getElementById('dashboardAlerts').innerHTML = alerts.length ? alerts.slice(0,5).map(p => `<div class="compact-item"><div><strong>${esc(p.name)}</strong><small>${esc(p.category)} · Threshold ${p.lowStockThreshold}</small></div><span class="status status-low">${p.quantity} left</span></div>`).join('') : '<div class="empty-state">All products are sufficiently stocked.</div>';
  drawCategoryChart(products);
}
function drawCategoryChart(products) {
  const totals = {};
  products.forEach(p => totals[p.category] = (totals[p.category] || 0) + p.quantity);
  const labels = Object.keys(totals);
  const values = Object.values(totals);
  const canvas = document.getElementById('categoryChart');
  if (categoryChart) categoryChart.destroy();
  categoryChart = new Chart(canvas, {type:'bar', data:{labels, datasets:[{label:'Units', data:values, backgroundColor:'#7188ed', borderRadius:6, maxBarThickness:34}]}, options:{plugins:{legend:{display:false}}, scales:{y:{beginAtZero:true, ticks:{precision:0}}, x:{grid:{display:false}}}}});
}
async function loadProducts() {
  const search = document.getElementById('searchInput')?.value || '';
  currentProducts = await api(`/api/products${search ? `?search=${encodeURIComponent(search)}` : ''}`);
  document.getElementById('productCount').textContent = `${currentProducts.length} product(s)`;
  document.getElementById('productsTable').innerHTML = currentProducts.length ? currentProducts.map(p => `<tr>
    <td>#${p.id}</td><td><span class="product-name">${esc(p.name)}</span></td><td>${esc(p.category)}</td><td>${money(p.price)}</td><td><strong>${p.quantity}</strong></td><td>${p.lowStockThreshold}</td><td>${status(p)}</td>
    <td><div class="action-group"><button class="action-btn" onclick="openStockModal(${p.id},'in')">＋ In</button><button class="action-btn" onclick="openStockModal(${p.id},'out')">－ Out</button><button class="action-btn" onclick="editProduct(${p.id})">Edit</button><button class="action-btn" onclick="deleteProduct(${p.id})">Delete</button></div></td>
  </tr>`).join('') : emptyRow(8, 'No matching products found.');
}
function openProductModal(product=null) {
  document.getElementById('productForm').reset();
  document.getElementById('productId').value = product?.id || '';
  document.getElementById('productModalTitle').textContent = product ? 'Edit product' : 'Add product';
  document.getElementById('productName').value = product?.name || '';
  document.getElementById('productCategory').value = product?.category || '';
  document.getElementById('productPrice').value = product?.price || '';
  document.getElementById('productQuantity').value = product?.quantity ?? 0;
  document.getElementById('productThreshold').value = product?.lowStockThreshold ?? 10;
  productModal.show();
}
function editProduct(id) { const product = currentProducts.find(p => p.id === id); if (product) openProductModal(product); }
async function saveProduct(event) {
  event.preventDefault();
  const id = document.getElementById('productId').value;
  const body = {name:document.getElementById('productName').value, category:document.getElementById('productCategory').value, price:Number(document.getElementById('productPrice').value), quantity:Number(document.getElementById('productQuantity').value), lowStockThreshold:Number(document.getElementById('productThreshold').value)};
  try {
    await api(id ? `/api/products/${id}` : '/api/products', {method:id?'PUT':'POST', body:JSON.stringify(body)});
    productModal.hide(); showNotice(id ? 'Product updated.' : 'Product created.'); await refreshAll();
  } catch (e) { showNotice(e.message, 'danger'); }
}
async function deleteProduct(id) {
  if (!confirm(`Delete product #${id}? Its stock history will also be removed.`)) return;
  try { await api(`/api/products/${id}`, {method:'DELETE'}); showNotice('Product deleted.'); await refreshAll(); }
  catch(e) { showNotice(e.message, 'danger'); }
}
function openStockModal(id, direction) {
  const p = currentProducts.find(x => x.id === id);
  document.getElementById('stockForm').reset();
  document.getElementById('stockProductId').value = id;
  document.getElementById('stockDirection').value = direction;
  document.getElementById('stockModalTitle').textContent = direction === 'in' ? 'Add stock' : 'Remove stock';
  document.getElementById('stockProductLabel').textContent = p ? `${p.name} · Current quantity: ${p.quantity}` : `Product #${id}`;
  stockModal.show();
}
async function saveStock(event) {
  event.preventDefault();
  const id = document.getElementById('stockProductId').value;
  const direction = document.getElementById('stockDirection').value;
  const body = {quantity:Number(document.getElementById('stockAmount').value), note:document.getElementById('stockNote').value};
  try { await api(`/api/products/${id}/stock/${direction}`, {method:'POST', body:JSON.stringify(body)}); stockModal.hide(); showNotice('Stock updated successfully.'); await refreshAll(); }
  catch(e) { showNotice(e.message, 'danger'); }
}
async function loadTransactions() {
  const rows = await api('/api/transactions');
  document.getElementById('transactionsTable').innerHTML = rows.length ? rows.map(t => `<tr><td>${dateTime(t.createdAt)}</td><td>${esc(t.product.name)} <span class="subtext">#${t.product.id}</span></td><td><span class="status ${t.transactionType==='IN'?'status-ok':'status-low'}">${t.transactionType}</span></td><td>${t.transactionType==='IN'?'+':'−'}${t.quantityChanged}</td><td>${t.quantityAfter}</td><td>${esc(t.note || '—')}</td></tr>`).join('') : emptyRow(6,'No stock transactions recorded.');
}
async function loadAlerts() {
  const rows = await api('/api/products/low-stock');
  document.getElementById('alertsTable').innerHTML = rows.length ? rows.map(p => `<tr><td>#${p.id}</td><td><strong>${esc(p.name)}</strong></td><td>${esc(p.category)}</td><td><span class="status status-low">${p.quantity}</span></td><td>${p.lowStockThreshold}</td><td><button class="action-btn" onclick="showView('products');setTimeout(()=>openStockModal(${p.id},'in'),100)">＋ Add stock</button></td></tr>`).join('') : emptyRow(6,'No low-stock products. Everything looks good.');
}
async function logout() { try { await api('/api/auth/logout',{method:'POST'}); } finally { window.location.href='/login.html'; } }
function status(p) { return p.quantity <= p.lowStockThreshold ? '<span class="status status-low">Low stock</span>' : '<span class="status status-ok">In stock</span>'; }
function money(v) { return Number(v).toLocaleString('en-IN',{style:'currency',currency:'INR'}); }
function esc(v) { return String(v ?? '').replace(/[&<>"']/g, c => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c])); }
function emptyRow(n, text) { return `<tr><td colspan="${n}" class="empty-state">${text}</td></tr>`; }
function dateTime(v) { return new Date(v).toLocaleString(); }
function debounce(fn, wait) { let timer; return (...args) => { clearTimeout(timer); timer=setTimeout(()=>fn(...args),wait); }; }
