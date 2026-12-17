(function () {
    const CART_CALCULATE_URL = '/api/cart/calculate';
    const PRODUCTS_URL = '/products';
    const FREE_SHIPPING_THRESHOLD = 3000;

    const layoutEl = document.querySelector('[data-cart-layout]');
    const itemsBox = document.querySelector('[data-cart-items]');
    const emptyEl = document.querySelector('[data-empty]');
    const summaryTextEl = document.querySelector('[data-cart-summary]');
    const subtotalEl = document.querySelector('[data-subtotal]');
    const shippingEl = document.querySelector('[data-shipping]');
    const shippingHintEl = document.querySelector('[data-shipping-hint]');
    const totalEl = document.querySelector('[data-total]');
    const checkoutBtn = document.querySelector('[data-checkout]');
    const checkoutNoteEl = document.querySelector('[data-checkout-note]');

    let catalogMap = new Map();

    function formatMoney(value) {
        const num = Number(value) || 0;
        return num.toLocaleString('uk-UA', { minimumFractionDigits: 0, maximumFractionDigits: 2 }) + ' ₴';
    }

    function resolveImageUrl(path) {
        if (!path) return '/media/logo.png';
        if (/^(https?:)?\/\//.test(path) || path.startsWith('/')) return path;
        return '/media/' + path;
    }

    function updateBadge(cartItems) {
        const totalQty = cartItems.reduce((sum, item) => sum + (Number(item.quantity) || 0), 0);
        document.querySelectorAll('.cart-count, [data-cart-count]').forEach((el) => {
            el.textContent = String(totalQty);
        });
    }

    function setEmptyState(isEmpty) {
        if (layoutEl) layoutEl.hidden = isEmpty;
        if (emptyEl) emptyEl.hidden = !isEmpty;
        if (summaryTextEl) {
            summaryTextEl.textContent = isEmpty
                ? 'У кошику поки немає товарів.'
                : 'Товари, готові до наступного тренування.';
        }
    }

    function updateTotals(totalAmount) {
        const sum = Number(totalAmount) || 0;
        if (subtotalEl) subtotalEl.textContent = formatMoney(sum);
        if (totalEl) totalEl.textContent = formatMoney(sum);

        if (sum >= FREE_SHIPPING_THRESHOLD) {
            if (shippingEl) shippingEl.textContent = 'Безкоштовно';
            if (shippingHintEl) shippingHintEl.textContent = 'Тобі доступна безкоштовна доставка!';
        } else {
            const left = FREE_SHIPPING_THRESHOLD - sum;
            if (shippingEl) shippingEl.textContent = 'За тарифами перевізника';
            if (shippingHintEl) {
                shippingHintEl.textContent = `До безкоштовної доставки залишилось ${formatMoney(left)}`;
            }
        }
    }

    function buildCartItemRow(item) {
        const meta = catalogMap.get(Number(item.productId)) || {};
        const name = item.name || meta.name || `Товар #${item.productId}`;
        const price = Number(item.price != null ? item.price : meta.price) || 0;
        const quantity = Number(item.quantity) || 1;
        const categoryName =
            typeof meta.category === 'string'
                ? meta.category
                : meta.category?.name || '';
        const image = resolveImageUrl(item.image || meta.image);

        const article = document.createElement('article');
        article.className = 'cart-item';
        article.dataset.productId = String(item.productId);

        const imgLink = document.createElement('a');
        imgLink.className = 'cart-item-image';
        imgLink.href = `/product?id=${encodeURIComponent(item.productId)}`;

        const img = document.createElement('img');
        img.src = image;
        img.alt = name;
        img.addEventListener('error', () => {
            if (!img.src.endsWith('/media/logo.png')) img.src = '/media/logo.png';
        });
        imgLink.appendChild(img);

        const info = document.createElement('div');
        info.className = 'cart-item-info';

        if (categoryName) {
            const catEl = document.createElement('p');
            catEl.className = 'cart-item-category';
            catEl.textContent = categoryName;
            info.appendChild(catEl);
        }

        const title = document.createElement('h2');
        const titleLink = document.createElement('a');
        titleLink.href = `/product?id=${encodeURIComponent(item.productId)}`;
        titleLink.textContent = name;
        title.appendChild(titleLink);
        info.appendChild(title);

        const priceEl = document.createElement('p');
        priceEl.className = 'cart-item-price';
        priceEl.textContent = `${formatMoney(price)} / шт.`;
        info.appendChild(priceEl);

        const controls = document.createElement('div');
        controls.className = 'cart-item-controls';

        const qtyBox = document.createElement('div');
        qtyBox.className = 'quantity-control';

        const decBtn = document.createElement('button');
        decBtn.type = 'button';
        decBtn.dataset.action = 'decrease';
        decBtn.setAttribute('aria-label', 'Зменшити кількість');
        decBtn.textContent = '−';

        const out = document.createElement('output');
        out.textContent = String(quantity);

        const incBtn = document.createElement('button');
        incBtn.type = 'button';
        incBtn.dataset.action = 'increase';
        incBtn.setAttribute('aria-label', 'Збільшити кількість');
        incBtn.textContent = '+';

        qtyBox.append(decBtn, out, incBtn);

        const removeBtn = document.createElement('button');
        removeBtn.type = 'button';
        removeBtn.className = 'remove-item';
        removeBtn.dataset.action = 'remove';
        removeBtn.textContent = 'Видалити';

        controls.append(qtyBox, removeBtn);
        info.appendChild(controls);

        const lineTotal = document.createElement('div');
        lineTotal.className = 'cart-item-total';
        lineTotal.textContent = formatMoney(price * quantity);

        article.append(imgLink, info, lineTotal);
        return article;
    }

    async function loadCatalogMeta() {
        if (catalogMap.size > 0) return;
        try {
            const res = await fetch(PRODUCTS_URL, { headers: { Accept: 'application/json' } });
            if (!res.ok) return;
            const list = await res.json();
            if (Array.isArray(list)) {
                list.forEach((p) => catalogMap.set(Number(p.id), p));
            }
        } catch (e) {
            console.warn('Could not load products metadata:', e);
        }
    }

    async function fetchServerCart(cookieItems) {
        try {
            const res = await fetch(CART_CALCULATE_URL, {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json',
                    Accept: 'application/json',
                },
                body: JSON.stringify(cookieItems),
            });
            if (!res.ok) throw new Error('HTTP ' + res.status);
            return await res.json();
        } catch (e) {
            // Fallback по данным из /products, если /api/cart/calculate ещё не подключён
            let totalAmount = 0;
            const items = cookieItems
                .map((c) => {
                    const p = catalogMap.get(Number(c.productId));
                    if (!p) return null;
                    const price = Number(p.price) || 0;
                    totalAmount += price * c.quantity;
                    return {
                        productId: p.id,
                        name: p.name,
                        price,
                        quantity: c.quantity,
                    };
                })
                .filter(Boolean);
            return { items, totalAmount };
        }
    }

    async function renderCart() {
        const cookieItems = typeof getCartCookie === 'function' ? getCartCookie() : [];
        updateBadge(cookieItems);

        if (!cookieItems.length) {
            if (itemsBox) itemsBox.replaceChildren();
            updateTotals(0);
            setEmptyState(true);
            return;
        }

        setEmptyState(false);
        await loadCatalogMeta();

        const data = await fetchServerCart(cookieItems);
        const items = Array.isArray(data?.items) ? data.items : [];

        if (!items.length) {
            if (typeof clearCartCookie === 'function') clearCartCookie();
            updateBadge([]);
            updateTotals(0);
            setEmptyState(true);
            return;
        }

        const frag = document.createDocumentFragment();
        items.forEach((item) => frag.appendChild(buildCartItemRow(item)));
        itemsBox.replaceChildren(frag);

        updateTotals(data.totalAmount);
    }

    if (itemsBox) {
        itemsBox.addEventListener('click', (e) => {
            const btn = e.target.closest('[data-action]');
            if (!btn) return;
            const row = btn.closest('.cart-item');
            if (!row) return;

            const productId = Number(row.dataset.productId);
            const action = btn.dataset.action;
            const cart = getCartCookie();
            const current = cart.find((it) => Number(it.productId) === productId);
            if (!current) return;

            if (action === 'increase') {
                const maxStock = catalogMap.get(productId)?.stockQuantity;
                if (typeof maxStock === 'number' && maxStock > 0 && current.quantity >= maxStock) {
                    if (checkoutNoteEl) checkoutNoteEl.textContent = 'Досягнуто максимальну кількість товару на складі.';
                    return;
                }
                current.quantity += 1;
                setCartCookie(cart);
            } else if (action === 'decrease') {
                if (current.quantity <= 1) {
                    removeFromCartCookie(productId);
                } else {
                    current.quantity -= 1;
                    setCartCookie(cart);
                }
            } else if (action === 'remove') {
                removeFromCartCookie(productId);
            }

            if (checkoutNoteEl) checkoutNoteEl.textContent = '';
            renderCart();
        });
    }

    if (checkoutBtn) {
        checkoutBtn.addEventListener('click', () => {
            const cart = getCartCookie();
            if (!cart.length) return;
            window.location.href = '/checkout';
        });
    }

    renderCart();
})();