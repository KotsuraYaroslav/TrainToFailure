(function () {
    const API = {
        me: '/user',
        refresh: '/user/refresh',
    };

    const $ = (id) => document.getElementById(id);
    const goLogin = () => window.location.replace('/login');

    function clearSession() {
        localStorage.removeItem('accessToken');
        localStorage.removeItem('refreshToken');
    }

    async function refreshTokens() {
        const refreshToken = localStorage.getItem('refreshToken');
        if (!refreshToken) return false;
        try {
            const res = await fetch(API.refresh, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ refreshToken }),
            });
            if (!res.ok) return false;
            const data = await res.json();
            localStorage.setItem('accessToken', data.token);
            if (data.refreshToken) localStorage.setItem('refreshToken', data.refreshToken);
            return true;
        } catch {
            return false;
        }
    }

    async function authFetch(url, retried = false) {
        const token = localStorage.getItem('accessToken');
        if (!token) throw new Error('NO_TOKEN');

        const res = await fetch(url, { headers: { Authorization: 'Bearer ' + token } });

        if (res.status === 401 && !retried) {
            if (await refreshTokens()) return authFetch(url, true);
        }
        if (res.status === 401) throw new Error('UNAUTHORIZED');
        return res;
    }
    function formatDate(value) {
        const d = new Date(value);
        if (isNaN(d)) return '';
        return d.toLocaleDateString('uk-UA', { day: 'numeric', month: 'long', year: 'numeric' });
    }

    function money(v) {
        const n = Number(v);
        return isNaN(n) ? String(v) : n.toLocaleString('uk-UA') + ' ₴';
    }

    function el(tag, className, text) {
        const node = document.createElement(tag);
        if (className) node.className = className;
        if (text != null) node.textContent = text;
        return node;
    }

    function pick(obj, keys) {
        for (const k of keys) {
            if (obj && obj[k] != null && obj[k] !== '') return obj[k];
        }
        return null;
    }

    function imageSrc(path) {
        if (!path) return null;
        if (/^(https?:)?\/\//.test(path) || path.startsWith('/')) return path;
        return '/media/' + path;
    }

    const STATUS = {
        PENDING: ['', 'Очікує обробки'],
        APPROVED: ['', 'Підтверджено'],
        SUCCESSFUL: ['delivered', 'Доставлено'],
        CANCELLED: ['', 'Скасовано'],
    };

    function setAddress(text) {
        const box = $('account-address');
        box.textContent = '';
        String(text).split(/\r?\n/).filter(Boolean).forEach((line, i) => {
            if (i) box.appendChild(document.createElement('br'));
            box.appendChild(document.createTextNode(line));
        });
        $('account-address-block').hidden = false;
    }

    function renderProfile(user) {
        const first = user.name || '';
        const last = user.surname || '';
        const fullName = (first + ' ' + last).trim() || user.email || '';

        $('account-greeting').textContent = first ? 'Привіт, ' + first + '.' : 'Привіт.';
        $('account-name').textContent = fullName;
        $('account-email').textContent = user.email || '';
        $('account-avatar').textContent =
            ((first[0] || '') + (last[0] || '')).toUpperCase() || (user.email || '?')[0].toUpperCase();

        if (user.address) {
            setAddress(user.address);
        } else {
            const withAddress = (user.orders || []).find((o) => o && o.shippingAddress);
            if (withAddress) setAddress(withAddress.shippingAddress);
        }
    }
    
    function renderItem(item) {
        const product = item.product || {};
        const name = pick(item, ['productName', 'name', 'title']) || pick(product, ['name', 'title']);
        const productId = pick(item, ['productId', 'productID']) ?? pick(product, ['id']);
        const price = pick(item, ['price', 'unitPrice']) ?? pick(product, ['price']);
        const qty = pick(item, ['quantity', 'qty', 'count']);
        const image = imageSrc(
            pick(item, ['imageUrl', 'image', 'imagePath', 'imageFile']) ||
            pick(product, ['imageUrl', 'image', 'imagePath', 'imageFile']));

        const row = el('div', 'account-order-item');

        if (image) {
            const img = el('img');
            img.alt = '';
            img.src = image;
            img.addEventListener('error', () => img.remove());
            row.appendChild(img);
        } else {
            row.style.gridTemplateColumns = '1fr';
        }

        const info = el('div');
        info.appendChild(el('h3', null, name || (productId != null ? 'Товар №' + productId : 'Товар')));

        const parts = [];
        if (price != null) parts.push(money(price));
        if (qty != null) parts.push('× ' + qty);
        if (parts.length) info.appendChild(el('span', null, parts.join(' ')));

        row.appendChild(info);
        return row;
    }

    function renderOrders(orders) {
        const box = $('account-orders');
        const empty = $('account-orders-empty');

        if (!orders.length) {
            empty.hidden = false;
            return;
        }
        empty.hidden = true;

        const dateOf = (o) => new Date(pick(o, ['createdAt', 'date', 'orderDate', 'created']) || 0).getTime() || 0;
        const sorted = orders.slice().sort((a, b) => dateOf(b) - dateOf(a) || (b.id || 0) - (a.id || 0));

        const SKIP = /^(id|number|orderid|status|createdat|date|orderdate|created|total|totalprice|totalamount|sum|shippingaddress|user_?id|customer_?id)$/i;

        sorted.forEach((order) => {
            const id = pick(order, ['number', 'id', 'orderId']);
            const statusRaw = pick(order, ['status']);
            const [cls, label] = statusRaw
                ? (STATUS[String(statusRaw).toUpperCase()] || ['', String(statusRaw)])
                : ['', ''];

            const article = el('article', 'account-order');

            const top = el('div', 'account-order-top');
            top.appendChild(el('strong', null, 'Замовлення' + (id != null ? ' №' + id : '')));
            if (label) top.appendChild(el('span', ('account-status ' + cls).trim(), label));
            article.appendChild(top);

            const date = pick(order, ['createdAt', 'date', 'orderDate', 'created']);
            if (date) article.appendChild(el('p', 'account-order-date', formatDate(date) || String(date)));

            const itemKeys = Object.keys(order).filter(
                (k) => Array.isArray(order[k]) && order[k].every((x) => x && typeof x === 'object'));
            itemKeys.forEach((k) => order[k].forEach((item) => article.appendChild(renderItem(item))));

            const ship = pick(order, ['shippingAddress']);
            if (ship) article.appendChild(el('p', 'account-order-date', 'Адреса доставки: ' + ship));
            Object.entries(order).forEach(([k, v]) => {
                if (SKIP.test(k) || itemKeys.includes(k) || v == null || v === '') return;
                const text = typeof v === 'object'
                    ? Object.values(v).filter((x) => x != null && typeof x !== 'object').join(', ')
                    : String(v);
                if (text) article.appendChild(el('p', 'account-order-date', k + ': ' + text));
            });

            const total = pick(order, ['total', 'totalPrice', 'totalAmount', 'sum']);
            if (total != null) article.appendChild(el('p', 'account-order-date', 'Разом: ' + money(total)));

            box.appendChild(article);
        });
    }

    function showError(message) {
        const e = $('account-error');
        e.textContent = message;
        e.hidden = false;
    }

    async function init() {
        if (!localStorage.getItem('accessToken')) return goLogin();

        try {
            const res = await authFetch(API.me);
            if (!res.ok) throw new Error('PROFILE_FAILED');
            const user = await res.json();
            renderProfile(user);
            renderOrders(Array.isArray(user.orders) ? user.orders : []);
        } catch (err) {
            if (err.message === 'NO_TOKEN' || err.message === 'UNAUTHORIZED') {
                clearSession();
                return goLogin();
            }
            $('account-name').textContent = '';
            showError('Не вдалося завантажити профіль. Спробуй оновити сторінку.');
        }
    }

    const logout = $('account-logout');
    if (logout) logout.addEventListener('click', clearSession);

    init();
})();