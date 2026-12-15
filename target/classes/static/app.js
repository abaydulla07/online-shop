// Глобальное состояние приложения на фронтенде
let products = [];
let promoCodes = [];
let orders = [];
let cart = []; // массив объектов: { productId, name, price, quantity }
let appliedPromo = null; // объект PromoCode, если промокод применён

// Встроенная заглушка на случай, если внешняя ссылка на картинку не загрузится
const FALLBACK_IMAGE = "data:image/svg+xml;utf8," + encodeURIComponent(
    `<svg xmlns="http://www.w3.org/2000/svg" width="400" height="260" viewBox="0 0 400 260">
        <rect width="400" height="260" fill="#cbd5e1"/>
        <text x="50%" y="50%" dominant-baseline="middle" text-anchor="middle"
              fill="#334155" font-family="Arial, sans-serif" font-size="20" font-weight="bold">
            Нет изображения
        </text>
    </svg>`
);

// Инициализация при загрузке страницы
document.addEventListener("DOMContentLoaded", async () => {
    await loadProducts();
    await loadPromoCodes();
    await loadOrders();
});

// =========================================================================
// УНИВЕРСАЛЬНЫЙ ПОМОЩНИК ДЛЯ ЗАПРОСОВ К REST API
// =========================================================================
async function apiRequest(url, options = {}) {
    const response = await fetch(url, {
        headers: { "Content-Type": "application/json" },
        ...options
    });

    const data = await response.json().catch(() => ({}));

    if (!response.ok) {
        // Выбрасываем сообщение об ошибке, которое вернул GlobalExceptionHandler
        throw new Error(data.error || "Ошибка при выполнении запроса к серверу");
    }

    return data;
}

function showToast(message, type = "success") {
    const toast = document.getElementById("toast");
    toast.textContent = message;
    toast.className = `toast ${type}`;
    setTimeout(() => {
        toast.classList.add("hidden");
    }, 3500);
}

function formatMoney(amount) {
    return Number(amount).toLocaleString("ru-RU") + " ₸";
}

// =========================================================================
// ПЕРЕКЛЮЧЕНИЕ РАЗДЕЛОВ И ВКЛАДОК
// =========================================================================
function switchMainSection(section) {
    const storeSection = document.getElementById("store-section");
    const adminSection = document.getElementById("admin-section");
    const navStoreBtn = document.getElementById("nav-store-btn");
    const navAdminBtn = document.getElementById("nav-admin-btn");

    if (section === "store") {
        storeSection.classList.remove("hidden");
        adminSection.classList.add("hidden");
        navStoreBtn.classList.add("active");
        navAdminBtn.classList.remove("active");
        loadProducts();
    } else {
        storeSection.classList.add("hidden");
        adminSection.classList.remove("hidden");
        navStoreBtn.classList.remove("active");
        navAdminBtn.classList.add("active");
        loadProducts();
        loadPromoCodes();
        loadOrders();
    }
}

function switchStoreTab(tab) {
    const catalogView = document.getElementById("catalog-view");
    const ordersView = document.getElementById("my-orders-view");
    const catalogBtn = document.getElementById("tab-catalog-btn");
    const ordersBtn = document.getElementById("tab-my-orders-btn");

    if (tab === "catalog") {
        catalogView.classList.remove("hidden");
        ordersView.classList.add("hidden");
        catalogBtn.classList.add("active");
        ordersBtn.classList.remove("active");
    } else {
        catalogView.classList.add("hidden");
        ordersView.classList.remove("hidden");
        catalogBtn.classList.remove("active");
        ordersBtn.classList.add("active");
        loadOrders();
    }
}

// =========================================================================
// ЗАГРУЗКА И ОТОБРАЖЕНИЕ ТОВАРОВ (ВИТРИНА + АДМИНКА)
// =========================================================================
async function loadProducts() {
    try {
        const searchValue = document.getElementById("search-input").value.trim();
        const url = searchValue
            ? `/api/products?search=${encodeURIComponent(searchValue)}`
            : "/api/products";

        products = await apiRequest(url);
        updateCategoryFilterOptions();
        syncCartWithActualStock();
        renderProducts();
        renderAdminProducts();
        renderCart();
    } catch (err) {
        showToast(err.message, "error");
    }
}

function onSearchInput() {
    loadProducts();
}

function updateCategoryFilterOptions() {
    const select = document.getElementById("category-filter");
    const currentVal = select.value;
    const categories = [...new Set(products.map(p => p.category))];

    select.innerHTML = `<option value="">Все категории</option>`;
    categories.forEach(cat => {
        const option = document.createElement("option");
        option.value = cat;
        option.textContent = cat;
        select.appendChild(option);
    });
    select.value = categories.includes(currentVal) ? currentVal : "";
}

function renderProducts() {
    const grid = document.getElementById("products-grid");
    const selectedCategory = document.getElementById("category-filter").value;

    const filtered = selectedCategory
        ? products.filter(p => p.category === selectedCategory)
        : products;

    if (filtered.length === 0) {
        grid.innerHTML = `<p class="empty-text">Товары не найдены</p>`;
        return;
    }

    grid.innerHTML = filtered.map(product => {
        const inCartItem = cart.find(item => item.productId === product.id);
        const inCartQty = inCartItem ? inCartItem.quantity : 0;
        const availableToAdd = product.stockQuantity - inCartQty;
        const isOutOfStock = product.stockQuantity <= 0;

        return `
            <div class="product-card">
                <img class="product-img"
                     src="${product.imageUrl || FALLBACK_IMAGE}"
                     alt="${product.name}"
                     onerror="this.src='${FALLBACK_IMAGE}'">
                <div class="product-body">
                    <span class="product-category">${product.category}</span>
                    <h3 class="product-title">${product.name}</h3>
                    <p class="product-desc">${product.description || ""}</p>
                    <div class="product-meta">
                        <span class="product-price">${formatMoney(product.price)}</span>
                        <span class="stock-pill ${isOutOfStock ? "stock-out" : "stock-in"}">
                            ${isOutOfStock ? "Нет в наличии" : `На складе: ${product.stockQuantity} шт.`}
                        </span>
                    </div>
                    <button class="btn btn-primary btn-full"
                            onclick="addToCart(${product.id})"
                            ${availableToAdd <= 0 ? "disabled" : ""}>
                        ${isOutOfStock
                            ? "Нет в наличии"
                            : availableToAdd <= 0
                                ? "Максимум в корзине"
                                : "В корзину"}
                    </button>
                </div>
            </div>
        `;
    }).join("");
}

// =========================================================================
// КОРЗИНА И ПРОМОКОДЫ
// =========================================================================
function syncCartWithActualStock() {
    // Если остатки на складе уменьшились, корректируем количество в корзине
    cart = cart.map(item => {
        const actualProduct = products.find(p => p.id === item.productId);
        if (!actualProduct || actualProduct.stockQuantity <= 0) {
            return null;
        }
        return {
            ...item,
            name: actualProduct.name,
            price: actualProduct.price,
            quantity: Math.min(item.quantity, actualProduct.stockQuantity)
        };
    }).filter(Boolean);
}

function addToCart(productId) {
    const product = products.find(p => p.id === productId);
    if (!product) return;

    const existing = cart.find(item => item.productId === productId);
    if (existing) {
        if (existing.quantity + 1 > product.stockQuantity) {
            showToast(`Нельзя добавить больше, чем есть на складе (${product.stockQuantity} шт.)`, "error");
            return;
        }
        existing.quantity += 1;
    } else {
        if (product.stockQuantity < 1) {
            showToast("Товар закончился на складе", "error");
            return;
        }
        cart.push({
            productId: product.id,
            name: product.name,
            price: product.price,
            quantity: 1
        });
    }

    renderProducts();
    renderCart();
}

function changeCartQuantity(productId, delta) {
    const item = cart.find(i => i.productId === productId);
    const product = products.find(p => p.id === productId);
    if (!item || !product) return;

    const newQty = item.quantity + delta;
    if (newQty <= 0) {
        removeFromCart(productId);
        return;
    }

    if (newQty > product.stockQuantity) {
        showToast(`На складе доступно только ${product.stockQuantity} шт.`, "error");
        return;
    }

    item.quantity = newQty;
    renderProducts();
    renderCart();
}

function removeFromCart(productId) {
    cart = cart.filter(item => item.productId !== productId);
    renderProducts();
    renderCart();
}

async function applyPromoCode() {
    const code = document.getElementById("promo-input").value.trim();
    if (!code) {
        showToast("Введите промокод", "error");
        return;
    }

    try {
        const promo = await apiRequest(`/api/promocodes/validate?code=${encodeURIComponent(code)}`);
        appliedPromo = promo;
        showToast(`Промокод ${promo.code} применён!`);
        renderCart();
    } catch (err) {
        appliedPromo = null;
        renderCart();
        showToast(err.message, "error");
    }
}

function removePromoCode() {
    appliedPromo = null;
    document.getElementById("promo-input").value = "";
    renderCart();
}

function renderCart() {
    const listEl = document.getElementById("cart-items-list");
    const countEl = document.getElementById("cart-items-count");
    const subtotalEl = document.getElementById("cart-subtotal");
    const discountRow = document.getElementById("discount-row");
    const discountEl = document.getElementById("cart-discount");
    const totalEl = document.getElementById("cart-total");
    const checkoutBtn = document.getElementById("checkout-btn");
    const appliedPromoBox = document.getElementById("applied-promo-info");
    const appliedPromoText = document.getElementById("applied-promo-text");

    const totalUnits = cart.reduce((sum, item) => sum + item.quantity, 0);
    countEl.textContent = `${totalUnits} шт.`;

    if (cart.length === 0) {
        listEl.innerHTML = `<p class="empty-text">Корзина пока пуста</p>`;
        checkoutBtn.disabled = true;
    } else {
        checkoutBtn.disabled = false;
        listEl.innerHTML = cart.map(item => `
            <div class="cart-item">
                <div class="cart-item-info">
                    <div class="cart-item-title">${item.name}</div>
                    <div class="cart-item-price">${formatMoney(item.price)} × ${item.quantity} = <b>${formatMoney(item.price * item.quantity)}</b></div>
                </div>
                <div class="qty-controls">
                    <button class="qty-btn" onclick="changeCartQuantity(${item.productId}, -1)">-</button>
                    <span>${item.quantity}</span>
                    <button class="qty-btn" onclick="changeCartQuantity(${item.productId}, 1)">+</button>
                    <button class="remove-item-btn" title="Удалить" onclick="removeFromCart(${item.productId})">×</button>
                </div>
            </div>
        `).join("");
    }

    // Подсчёт суммы и скидки
    const subtotal = cart.reduce((sum, item) => sum + Number(item.price) * item.quantity, 0);
    let discount = 0;

    if (appliedPromo) {
        appliedPromoBox.classList.remove("hidden");
        const desc = appliedPromo.discountType === "PERCENT"
            ? `-${appliedPromo.discountValue}%`
            : `-${formatMoney(appliedPromo.discountValue)}`;
        appliedPromoText.textContent = `Код ${appliedPromo.code} (${desc})`;

        if (subtotal > 0) {
            if (appliedPromo.discountType === "PERCENT") {
                discount = Math.round((subtotal * Number(appliedPromo.discountValue)) / 100 * 100) / 100;
            } else {
                discount = Number(appliedPromo.discountValue);
            }
            if (discount > subtotal) {
                discount = subtotal;
            }
        }
    } else {
        appliedPromoBox.classList.add("hidden");
    }

    const finalTotal = Math.max(0, subtotal - discount);

    subtotalEl.textContent = formatMoney(subtotal);
    if (discount > 0) {
        discountRow.classList.remove("hidden");
        discountEl.textContent = `-${formatMoney(discount)}`;
    } else {
        discountRow.classList.add("hidden");
    }
    totalEl.textContent = formatMoney(finalTotal);
}

// =========================================================================
// ОФОРМЛЕНИЕ ЗАКАЗА И ПРОСМОТР ЗАКАЗОВ
// =========================================================================
async function checkoutOrder() {
    if (cart.length === 0) return;

    const customerName = document.getElementById("customer-name-input").value.trim();
    const payload = {
        customerName: customerName || "Покупатель",
        promoCode: appliedPromo ? appliedPromo.code : null,
        items: cart.map(item => ({
            productId: item.productId,
            quantity: item.quantity
        }))
    };

    try {
        const createdOrder = await apiRequest("/api/orders", {
            method: "POST",
            body: JSON.stringify(payload)
        });

        // Очищаем корзину и сбрасываем промокод после успешного оформления
        cart = [];
        appliedPromo = null;
        document.getElementById("promo-input").value = "";

        showToast(`Заказ №${createdOrder.id} успешно оформлен!`);
        await loadProducts();
        await loadOrders();
    } catch (err) {
        showToast(err.message, "error");
    }
}

async function loadOrders() {
    try {
        orders = await apiRequest("/api/orders");
        document.getElementById("orders-count-badge").textContent = orders.length;
        renderCustomerOrders();
        renderAdminOrders();
    } catch (err) {
        showToast(err.message, "error");
    }
}

function getStatusLabel(status) {
    if (status === "NEW") return "Новый";
    if (status === "PAID") return "Оплачен";
    if (status === "CANCELLED") return "Отменён";
    return status;
}

function renderCustomerOrders() {
    const container = document.getElementById("customer-orders-list");
    if (orders.length === 0) {
        container.innerHTML = `<p class="empty-text">Вы ещё не оформили ни одного заказа.</p>`;
        return;
    }

    container.innerHTML = orders.map(order => `
        <div class="order-card">
            <div class="order-card-top">
                <div>
                    <strong>Заказ №${order.id}</strong> · <span>${order.customerName}</span>
                    <div class="muted-text">${new Date(order.createdAt).toLocaleString("ru-RU")}</div>
                </div>
                <span class="status-badge status-${order.status}">${getStatusLabel(order.status)}</span>
            </div>
            <ul class="order-items-ul">
                ${order.items.map(item => `
                    <li>
                        <span>${item.productName} × ${item.quantity} шт.</span>
                        <span>${formatMoney(item.priceAtPurchase * item.quantity)}</span>
                    </li>
                `).join("")}
            </ul>
            <div class="order-card-bottom">
                <span class="muted-text">
                    ${order.appliedPromoCode
                        ? `Промокод: ${order.appliedPromoCode} (скидка ${formatMoney(order.discountAmount)})`
                        : "Без промокода"}
                </span>
                <span>Итого: ${formatMoney(order.totalAmount)}</span>
            </div>
        </div>
    `).join("");
}

// =========================================================================
// АДМИН-ПАНЕЛЬ: ТОВАРЫ, ПРОМОКОДЫ И СТАТУСЫ ЗАКАЗОВ
// =========================================================================
function renderAdminProducts() {
    const tbody = document.getElementById("admin-products-tbody");
    tbody.innerHTML = products.map(p => `
        <tr>
            <td>#${p.id}</td>
            <td>
                <div class="table-product-cell">
                    <img class="table-thumb" src="${p.imageUrl || FALLBACK_IMAGE}" onerror="this.src='${FALLBACK_IMAGE}'">
                    <div>
                        <strong>${p.name}</strong>
                        <div class="muted-text">${(p.description || "").slice(0, 60)}...</div>
                    </div>
                </div>
            </td>
            <td>${p.category}</td>
            <td><b>${formatMoney(p.price)}</b></td>
            <td>
                <div class="stock-controls">
                    <button class="qty-btn" onclick="changeProductStock(${p.id}, -1)" title="Уменьшить на 1">-1</button>
                    <span class="stock-pill ${p.stockQuantity > 0 ? "stock-in" : "stock-out"}">${p.stockQuantity} шт.</span>
                    <button class="qty-btn" onclick="changeProductStock(${p.id}, 1)" title="Пополнить на 1">+1</button>
                    <button class="qty-btn" onclick="changeProductStock(${p.id}, 5)" title="Пополнить на 5">+5</button>
                </div>
            </td>
            <td>
                <button class="btn btn-secondary btn-sm" onclick="openProductModal(${p.id})">Изменить</button>
                <button class="btn btn-danger btn-sm" onclick="deleteProduct(${p.id})">Удалить</button>
            </td>
        </tr>
    `).join("");
}

async function changeProductStock(productId, delta) {
    try {
        await apiRequest(`/api/products/${productId}/stock`, {
            method: "PATCH",
            body: JSON.stringify({ delta })
        });
        showToast("Остаток на складе обновлён");
        await loadProducts();
    } catch (err) {
        showToast(err.message, "error");
    }
}

function openProductModal(productId = null) {
    const modal = document.getElementById("product-modal");
    const title = document.getElementById("product-modal-title");
    document.getElementById("product-form").reset();

    if (productId) {
        const product = products.find(p => p.id === productId);
        if (!product) return;
        title.textContent = `Редактирование товара #${product.id}`;
        document.getElementById("product-id").value = product.id;
        document.getElementById("product-name").value = product.name;
        document.getElementById("product-category").value = product.category;
        document.getElementById("product-price").value = product.price;
        document.getElementById("product-stock").value = product.stockQuantity;
        document.getElementById("product-image").value = product.imageUrl || "";
        document.getElementById("product-description").value = product.description || "";
    } else {
        title.textContent = "Добавление нового товара";
        document.getElementById("product-id").value = "";
    }

    modal.classList.remove("hidden");
}

function closeProductModal() {
    document.getElementById("product-modal").classList.add("hidden");
}

async function saveProduct(event) {
    event.preventDefault();

    const id = document.getElementById("product-id").value;
    const payload = {
        name: document.getElementById("product-name").value.trim(),
        category: document.getElementById("product-category").value.trim(),
        price: Number(document.getElementById("product-price").value),
        stockQuantity: Number(document.getElementById("product-stock").value),
        imageUrl: document.getElementById("product-image").value.trim(),
        description: document.getElementById("product-description").value.trim()
    };

    try {
        if (id) {
            await apiRequest(`/api/products/${id}`, {
                method: "PUT",
                body: JSON.stringify(payload)
            });
            showToast("Товар успешно обновлён");
        } else {
            await apiRequest("/api/products", {
                method: "POST",
                body: JSON.stringify(payload)
            });
            showToast("Новый товар добавлен в каталог");
        }
        closeProductModal();
        await loadProducts();
    } catch (err) {
        showToast(err.message, "error");
    }
}

async function deleteProduct(productId) {
    if (!confirm("Вы уверены, что хотите удалить этот товар?")) return;

    try {
        await apiRequest(`/api/products/${productId}`, { method: "DELETE" });
        showToast("Товар удалён");
        await loadProducts();
    } catch (err) {
        showToast(err.message, "error");
    }
}

// --- Промокоды в админке ---
async function loadPromoCodes() {
    try {
        promoCodes = await apiRequest("/api/promocodes");
        renderAdminPromoCodes();
    } catch (err) {
        showToast(err.message, "error");
    }
}

function renderAdminPromoCodes() {
    const tbody = document.getElementById("admin-promos-tbody");
    tbody.innerHTML = promoCodes.map(promo => `
        <tr>
            <td>#${promo.id}</td>
            <td><strong>${promo.code}</strong></td>
            <td>${promo.discountType === "PERCENT" ? "Процент (%)" : "Фиксированная сумма"}</td>
            <td>${promo.discountType === "PERCENT" ? `${promo.discountValue}%` : formatMoney(promo.discountValue)}</td>
            <td>
                <span class="stock-pill ${promo.active ? "stock-in" : "stock-out"}">
                    ${promo.active ? "Активен" : "Отключён"}
                </span>
            </td>
            <td>
                <button class="btn btn-secondary btn-sm" onclick="togglePromoCode(${promo.id})">
                    ${promo.active ? "Выключить" : "Включить"}
                </button>
                <button class="btn btn-danger btn-sm" onclick="deletePromoCode(${promo.id})">Удалить</button>
            </td>
        </tr>
    `).join("");
}

async function createPromoCode(event) {
    event.preventDefault();

    const payload = {
        code: document.getElementById("new-promo-code").value.trim(),
        discountType: document.getElementById("new-promo-type").value,
        discountValue: Number(document.getElementById("new-promo-value").value),
        active: document.getElementById("new-promo-active").checked
    };

    try {
        await apiRequest("/api/promocodes", {
            method: "POST",
            body: JSON.stringify(payload)
        });
        event.target.reset();
        document.getElementById("new-promo-active").checked = true;
        showToast("Промокод создан");
        await loadPromoCodes();
    } catch (err) {
        showToast(err.message, "error");
    }
}

async function togglePromoCode(promoId) {
    try {
        await apiRequest(`/api/promocodes/${promoId}/toggle`, { method: "PATCH" });
        showToast("Статус промокода изменён");
        await loadPromoCodes();
    } catch (err) {
        showToast(err.message, "error");
    }
}

async function deletePromoCode(promoId) {
    if (!confirm("Удалить этот промокод?")) return;
    try {
        await apiRequest(`/api/promocodes/${promoId}`, { method: "DELETE" });
        showToast("Промокод удалён");
        await loadPromoCodes();
    } catch (err) {
        showToast(err.message, "error");
    }
}

// --- Управление заказами в админке ---
function renderAdminOrders() {
    const tbody = document.getElementById("admin-orders-tbody");
    if (orders.length === 0) {
        tbody.innerHTML = `<tr><td colspan="7" class="empty-text">Заказов пока нет</td></tr>`;
        return;
    }

    tbody.innerHTML = orders.map(order => `
        <tr>
            <td><strong>#${order.id}</strong></td>
            <td>${new Date(order.createdAt).toLocaleString("ru-RU")}</td>
            <td>${order.customerName}</td>
            <td>
                ${order.items.map(i => `<div>${i.productName} × ${i.quantity} шт. (${formatMoney(i.priceAtPurchase)})</div>`).join("")}
            </td>
            <td>
                <b>${formatMoney(order.totalAmount)}</b>
                ${order.appliedPromoCode ? `<div class="muted-text">Промокод: ${order.appliedPromoCode} (-${formatMoney(order.discountAmount)})</div>` : ""}
            </td>
            <td><span class="status-badge status-${order.status}">${getStatusLabel(order.status)}</span></td>
            <td>
                <select class="input" style="max-width: 150px;"
                        onchange="changeOrderStatus(${order.id}, this.value)"
                        ${order.status === "CANCELLED" ? "disabled" : ""}>
                    <option value="NEW" ${order.status === "NEW" ? "selected" : ""}>NEW (Новый)</option>
                    <option value="PAID" ${order.status === "PAID" ? "selected" : ""}>PAID (Оплачен)</option>
                    <option value="CANCELLED" ${order.status === "CANCELLED" ? "selected" : ""}>CANCELLED (Отменён)</option>
                </select>
            </td>
        </tr>
    `).join("");
}

async function changeOrderStatus(orderId, newStatus) {
    try {
        await apiRequest(`/api/orders/${orderId}/status`, {
            method: "PATCH",
            body: JSON.stringify({ status: newStatus })
        });
        showToast(
            newStatus === "CANCELLED"
                ? `Заказ №${orderId} отменён, товары возвращены на склад!`
                : `Статус заказа №${orderId} обновлён`
        );
        await loadOrders();
        await loadProducts();
    } catch (err) {
        showToast(err.message, "error");
        await loadOrders();
    }
}
