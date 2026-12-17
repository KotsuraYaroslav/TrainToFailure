document.addEventListener('DOMContentLoaded', () => {
    const itemsContainer = document.querySelector('[data-order-items]');
    const subtotalEl = document.querySelector('[data-order-subtotal]');
    const shippingEl = document.querySelector('[data-order-shipping]');
    const totalEl = document.querySelector('[data-order-total]');
    const form = document.querySelector('[data-checkout-form]');
    const statusEl = document.querySelector('[data-checkout-status]');

    const FREE_SHIPPING_THRESHOLD = 3000;
    const DEFAULT_SHIPPING_COST = 150;

    let calculatedCart = {
        items: [],
        totalAmount: 0,
    };

    function setStatus(message, isError = false) {
        if (!statusEl) return;
        statusEl.textContent = message;
        statusEl.style.color = isError ? '#b91c1c' : '';
    }

    function getJwtToken() {
        return (
            localStorage.getItem('jwt_token') ||
            localStorage.getItem('token') ||
            localStorage.getItem('accessToken') ||
            ''
        );
    }

    function buildAuthHeaders() {
        const token = getJwtToken();
        const headers = {
            'Content-Type': 'application/json',
            Accept: 'application/json',
        };
        if (token) {
            headers.Authorization = `Bearer ${token}`;
        }
        return headers;
    }

    function readCartItems() {
        if (typeof getCartCookie === 'function') {
            const cookieCart = getCartCookie();
            if (Array.isArray(cookieCart)) {
                return cookieCart
                    .map((item) => ({
                        productId: Number(item.productId ?? item.id),
                        quantity: Number(item.quantity) || 0,
                    }))
                    .filter((item) => item.productId > 0 && item.quantity > 0);
            }
        }
        return [];
    }

    function formatPrice(value) {
        const num = Number(value) || 0;
        return `${num.toLocaleString('uk-UA')} ₴`;
    }

    function renderSummary(subtotal) {
        const cleanSubtotal = Number(subtotal) || 0;
        const shipping =
            cleanSubtotal === 0 || cleanSubtotal >= FREE_SHIPPING_THRESHOLD
                ? 0
                : DEFAULT_SHIPPING_COST;
        const total = cleanSubtotal + shipping;

        if (subtotalEl) {
            subtotalEl.textContent = formatPrice(cleanSubtotal);
        }
        if (shippingEl) {
            shippingEl.textContent = shipping === 0 ? 'Безкоштовно' : formatPrice(shipping);
        }
        if (totalEl) {
            totalEl.textContent = formatPrice(total);
        }
    }

    function renderOrderItems(items, serverTotalAmount) {
        if (!itemsContainer) return;

        if (!items || items.length === 0) {
            itemsContainer.innerHTML =
                '<p class="checkout-status">Кошик порожній. Додайте товари перед оформленням замовлення.</p>';
            renderSummary(0);
            return;
        }

        itemsContainer.innerHTML = items
            .map((item) => {
                const name = item.name || item.productName || `Товар #${item.productId}`;
                const quantity = Number(item.quantity) || 1;
                const unitPrice = Number(item.price ?? item.unitPrice ?? 0);
                const lineTotal = Number(item.lineTotal ?? unitPrice * quantity);
                const imageSrc = item.image || item.imageUrl || '/media/logo.png';

                return `
          <div class="order-item">
            <img src="${imageSrc}" alt="${name}" />
            <div class="order-item-copy">
              <strong class="order-item-name">${name}</strong>
              <span>Кількість: ${quantity} × ${formatPrice(unitPrice)}</span>
            </div>
            <strong class="order-item-price">${formatPrice(lineTotal)}</strong>
          </div>
        `;
            })
            .join('');

        const subtotal =
            serverTotalAmount != null
                ? Number(serverTotalAmount)
                : items.reduce((sum, item) => {
                    const quantity = Number(item.quantity) || 1;
                    const unitPrice = Number(item.price ?? item.unitPrice ?? 0);
                    const lineTotal = item.lineTotal != null ? Number(item.lineTotal) : unitPrice * quantity;
                    return sum + lineTotal;
                }, 0);

        renderSummary(subtotal);
    }

    async function calculateCartOnServer(cartItems) {
        const res = await fetch('/cart/calculate', {
            method: 'POST',
            headers: buildAuthHeaders(),
            body: JSON.stringify(cartItems),
        });

        if (!res.ok) {
            const errText = await res.text().catch(() => '');
            throw new Error(errText || `Не вдалося розрахувати кошик (${res.status})`);
        }

        return res.json();
    }

    async function loadCheckoutItems() {
        if (typeof updateCartBadge === 'function') {
            updateCartBadge();
        }

        const cartItems = readCartItems();
        if (cartItems.length === 0) {
            calculatedCart = { items: [], totalAmount: 0 };
            renderOrderItems([], 0);
            return;
        }

        try {
            const data = await calculateCartOnServer(cartItems);
            const items = Array.isArray(data) ? data : data.items || [];
            const totalAmount = Array.isArray(data) ? null : data.totalAmount;

            calculatedCart = { items, totalAmount };
            renderOrderItems(items, totalAmount);
        } catch (err) {
            setStatus(err.message || 'Помилка завантаження товарів з кошика.', true);
            renderOrderItems([], 0);
        }
    }

    async function createOrderRequest(payload) {
        const res = await fetch('/order', {
            method: 'POST',
            headers: buildAuthHeaders(),
            body: JSON.stringify(payload),
        });

        if (!res.ok) {
            const errText = await res.text().catch(() => '');
            throw new Error(errText || `Помилка створення замовлення (${res.status})`);
        }

        return res.json();
    }

    async function createStripeSessionRequest(orderId) {
        const res = await fetch(`/api/payments/stripe/checkout-session/${orderId}`, {
            method: 'POST',
            headers: buildAuthHeaders(),
        });

        if (!res.ok) {
            const errText = await res.text().catch(() => '');
            throw new Error(errText || `Помилка створення платіжної сесії (${res.status})`);
        }

        return res.json();
    }

    loadCheckoutItems();

    if (!form) return;

    form.addEventListener('submit', async (event) => {
        event.preventDefault();

        const cartItems = readCartItems();
        if (cartItems.length === 0) {
            setStatus('Кошик порожній. Додайте товари перед оплатою.', true);
            return;
        }

        const token = getJwtToken();
        if (!token) {
            setStatus('Для оформлення замовлення потрібно увійти в акаунт.', true);
            window.location.href = '/login';
            return;
        }

        const submitBtn = form.querySelector('button[type="submit"]');
        if (submitBtn) submitBtn.disabled = true;
        setStatus('Створюємо замовлення та перенаправляємо на Stripe...');

        const formData = new FormData(form);
        const firstName = String(formData.get('firstName') || '').trim();
        const lastName = String(formData.get('lastName') || '').trim();
        const address = String(formData.get('address') || '').trim();
        const shippingAddress = `${firstName} ${lastName}, ${address}`.trim();

        try {
            const orderPayload = {
                shippingAdress: shippingAddress,
                shippingAddress: shippingAddress,
                items: calculatedCart.items.length > 0 ? calculatedCart.items : cartItems,
            };

            const createdOrder = await createOrderRequest(orderPayload);
            const orderId = createdOrder.id ?? createdOrder.orderId;

            if (!orderId) {
                throw new Error('Сервер не повернув ID створеного замовлення');
            }

            if (typeof clearCartCookie === 'function') {
                clearCartCookie();
            }
            if (typeof updateCartBadge === 'function') {
                updateCartBadge();
            }

            const sessionData = await createStripeSessionRequest(orderId);
            const checkoutUrl = sessionData.sessionUrl || sessionData.url;

            if (!checkoutUrl) {
                throw new Error('Не вдалося отримати посилання на оплату Stripe');
            }

            window.location.href = checkoutUrl;
        } catch (err) {
            setStatus(err.message || 'Сталася помилка під час оформлення замовлення.', true);
            if (submitBtn) submitBtn.disabled = false;
        }
    });
});