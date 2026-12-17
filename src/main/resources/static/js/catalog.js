(function () {
    const PRODUCTS_URL = '/products';
    const CART_COOKIE = 'ttf_cart';

    // Carousel slides use fixed keys; they are matched to DB categories by name fragments.
    const CATEGORY_ALIASES = {
        training: ['тренув', 'одяг', 'train', 'cloth'],
        fight: ['єдиноб', 'бойов', 'fight', 'box', 'martial'],
        footwear: ['взутт', 'кросів', 'shoe', 'foot'],
        fuel: ['харч', 'відновл', 'протеїн', 'nutrition', 'fuel', 'protein'],
    };

    const HEART =
        '<svg viewBox="0 0 24 24"><path d="M20.8 4.6a5.4 5.4 0 0 0-7.6 0L12 5.8l-1.2-1.2a5.4 5.4 0 0 0-7.6 7.6l1.2 1.2L12 21l7.6-7.6 1.2-1.2a5.4 5.4 0 0 0 0-7.6Z"/></svg>';

    const grid = document.querySelector('[data-catalog-grid]');
    const chipsBox = document.querySelector('[data-category-filters]');
    const countEl = document.querySelector('[data-result-count]');
    const emptyEl = document.querySelector('[data-empty-state]');
    const sortEl = document.querySelector('[data-catalog-sort]');
    const searchInputs = Array.from(document.querySelectorAll('[data-catalog-search], .search input'));
    const emptyDefaultText = emptyEl ? emptyEl.textContent : '';

    const state = { products: [], categories: [], category: 'all', query: '', sort: 'featured', pendingJump: null };

    // ---------- helpers ----------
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

    function money(v) {
        return Number(v).toLocaleString('uk-UA') + ' ₴';
    }

    // "gloves.png" -> "/media/gloves.png"; full URLs and absolute paths stay as is
    function imageSrc(path) {
        if (!path) return null;
        if (/^(https?:)?\/\//.test(path) || path.startsWith('/')) return path;
        return '/media/' + path;
    }

    function load(key, fallback) {
        try {
            const raw = localStorage.getItem(key);
            return raw ? JSON.parse(raw) : fallback;
        } catch (e) {
            return fallback;
        }
    }

    function save(key, value) {
        try { localStorage.setItem(key, JSON.stringify(value)); } catch (e) { /* storage blocked */ }
    }

    function show(node, visible) {
        if (!node) return;
        node.hidden = !visible;
        node.style.display = visible ? 'block' : 'none';
    }

    // ---------- cart cookie integration ----------
    function readCartItems() {
        if (typeof window.getCartCookie === 'function') {
            return window.getCartCookie();
        }
        const match = document.cookie.split('; ').find((row) => row.startsWith(CART_COOKIE + '='));
        if (!match) return [];
        try {
            const parsed = JSON.parse(decodeURIComponent(match.split('=').slice(1).join('=')));
            return Array.isArray(parsed) ? parsed : [];
        } catch (e) {
            return [];
        }
    }

    function addItemToCart(productId, quantity = 1) {
        if (typeof window.addToCartCookie === 'function') {
            return window.addToCartCookie(productId, quantity);
        }
        const items = readCartItems();
        const existing = items.find((item) => Number(item.productId) === Number(productId));
        if (existing) {
            existing.quantity += Number(quantity) || 1;
        } else {
            items.push({ productId: Number(productId), quantity: Number(quantity) || 1 });
        }
        const maxAge = 7 * 24 * 60 * 60;
        document.cookie = `${CART_COOKIE}=${encodeURIComponent(JSON.stringify(items))}; path=/; max-age=${maxAge}; SameSite=Lax`;
        return items;
    }

    function updateCartCount() {
        const items = readCartItems();
        const total = items.reduce((sum, item) => sum + (Number(item.quantity) || 0), 0);
        if (typeof window.updateCartBadge === 'function') {
            window.updateCartBadge();
        }
        document.querySelectorAll('.cart-count, [data-cart-count]').forEach((badge) => {
            badge.textContent = String(total);
        });
    }

    // ---------- data ----------
    function normalize(p, index) {
        const cat = p.category;
        const categoryName = typeof cat === 'string' ? cat : (pick(cat, ['name', 'title']) || '');
        return {
            id: p.id,
            name: p.name || '',
            description: p.description || '',
            price: Number(p.price) || 0,
            image: imageSrc(p.image || p.imageUrl),
            category: categoryName,
            categorySlug: typeof cat === 'object' && cat ? (cat.slug || '') : '',
            rating: Number(p.rating) || 0,
            outOfStock: p.stockQuantity != null && Number(p.stockQuantity) <= 0,
            badge: p.badge || null,
            order: index,
        };
    }

    // ---------- rendering ----------
    const sorters = {
        featured: (a, b) => a.order - b.order,
        'price-asc': (a, b) => a.price - b.price,
        'price-desc': (a, b) => b.price - a.price,
        'name-asc': (a, b) => a.name.localeCompare(b.name, 'uk'),
    };

    function visibleProducts() {
        const q = state.query.trim().toLowerCase();
        return state.products
            .filter((p) => state.category === 'all' || p.category === state.category)
            .filter((p) => !q || (p.name + ' ' + p.category).toLowerCase().includes(q))
            .sort(sorters[state.sort] || sorters.featured);
    }

    function buildCard(p, favorites) {
        const card = el('article', 'catalog-card');
        card.dataset.product = '';
        card.dataset.id = p.id;

        const productUrl = `/product?id=${encodeURIComponent(p.id)}`;

        const imageBox = el('div', 'catalog-image');
        if (p.badge) imageBox.appendChild(el('span', 'badge', p.badge));

        const fav = el('button', 'favorite');
        fav.type = 'button';
        fav.dataset.favorite = '';
        fav.setAttribute('aria-label', 'Додати «' + p.name + '» в обране');
        fav.setAttribute('aria-pressed', favorites.includes(p.id) ? 'true' : 'false');
        fav.innerHTML = HEART;
        imageBox.appendChild(fav);

        const img = el('img');
        img.alt = p.name;
        img.loading = 'lazy';
        img.src = p.image || '/media/logo.png';
        img.addEventListener('error', () => {
            if (!img.src.endsWith('/media/logo.png')) img.src = '/media/logo.png';
        });

        const imgLink = el('a');
        imgLink.href = productUrl;
        imgLink.appendChild(img);
        imageBox.appendChild(imgLink);

        card.appendChild(imageBox);

        const info = el('div', 'catalog-info');
        if (p.rating > 0) info.appendChild(el('p', 'catalog-color', 'Рейтинг: ' + p.rating.toFixed(1) + ' ★'));

        const title = el('h2', null, p.name);
        if (p.description) title.title = p.description;

        const titleLink = el('a', 'catalog-title-link');
        titleLink.href = productUrl;
        titleLink.appendChild(title);
        info.appendChild(titleLink);

        if (p.category) info.appendChild(el('span', 'catalog-tag', p.category));
        info.appendChild(el('p', 'catalog-price', money(p.price)));

        const add = el('button', 'button button-outline catalog-add', p.outOfStock ? 'Немає в наявності' : 'Додати в кошик');
        add.type = 'button';
        add.dataset.addToBag = '';
        add.dataset.addedLabel = 'Додано в кошик';
        if (p.outOfStock) {
            add.disabled = true;
            add.style.opacity = '.5';
            add.style.cursor = 'not-allowed';
        }
        info.appendChild(add);

        card.appendChild(info);
        return card;
    }

    function render() {
        const list = visibleProducts();
        const favorites = load('favorites', []);

        const frag = document.createDocumentFragment();
        list.forEach((p) => frag.appendChild(buildCard(p, favorites)));
        grid.replaceChildren(frag);

        countEl.textContent = (countEl.dataset.label || 'Товарів: {count}').replace('{count}', list.length);
        emptyEl.textContent = emptyDefaultText;
        show(emptyEl, list.length === 0 && state.products.length > 0);
    }

    function buildChips() {
        state.categories = Array.from(new Set(state.products.map((p) => p.category).filter(Boolean)));
        state.categories.forEach((name) => {
            const chip = el('button', 'filter-chip', name);
            chip.type = 'button';
            chip.dataset.categoryFilter = name;
            chip.setAttribute('aria-pressed', 'false');
            chipsBox.appendChild(chip);
        });
    }

    function setCategory(name) {
        state.category = name;
        chipsBox.querySelectorAll('[data-category-filter]').forEach((chip) => {
            chip.setAttribute('aria-pressed', chip.dataset.categoryFilter === name ? 'true' : 'false');
        });
        render();
    }

    // carousel key -> category name: exact slug match first, then name/slug fragments
    function categoryForKey(key) {
        const cats = state.products
            .filter((p) => p.category)
            .map((p) => ({ name: p.category, slug: (p.categorySlug || '').toLowerCase() }));

        const exact = cats.find((c) => c.slug === key);
        if (exact) return exact.name;

        const words = CATEGORY_ALIASES[key] || [];
        const hit = cats.find((c) => words.some((w) => (c.name + ' ' + c.slug).toLowerCase().includes(w)));
        return hit ? hit.name : 'all';
    }

    // ---------- events ----------
    chipsBox.addEventListener('click', (e) => {
        const chip = e.target.closest('[data-category-filter]');
        if (chip) setCategory(chip.dataset.categoryFilter);
    });

    searchInputs.forEach((input) => {
        input.addEventListener('input', () => {
            state.query = input.value;
            searchInputs.forEach((other) => { if (other !== input) other.value = input.value; });
            render();
        });
    });

    sortEl.addEventListener('change', () => {
        state.sort = sortEl.value;
        render();
    });

    document.querySelectorAll('[data-jump-category]').forEach((slide) => {
        slide.addEventListener('click', () => {
            if (state.products.length) setCategory(categoryForKey(slide.dataset.jumpCategory));
            else state.pendingJump = slide.dataset.jumpCategory;
        });
    });

    grid.addEventListener('click', (e) => {
        const card = e.target.closest('[data-product]');
        if (!card) return;
        const id = Number(card.dataset.id);

        const fav = e.target.closest('[data-favorite]');
        if (fav) {
            const favorites = load('favorites', []);
            const idx = favorites.indexOf(id);
            if (idx === -1) favorites.push(id); else favorites.splice(idx, 1);
            save('favorites', favorites);
            fav.setAttribute('aria-pressed', idx === -1 ? 'true' : 'false');
            return;
        }

        const add = e.target.closest('[data-add-to-bag]');
        if (add && !add.disabled) {
            addItemToCart(id, 1);
            updateCartCount();

            const original = add.textContent;
            add.textContent = add.dataset.addedLabel || original;
            setTimeout(() => { add.textContent = original; }, 1600);
            return;
        }

        if (!e.target.closest('a, [data-favorite], [data-add-to-bag]')) {
            window.location.href = `/product?id=${encodeURIComponent(id)}`;
        }
    });

    // ---------- init ----------
    async function init() {
        updateCartCount();
        try {
            const res = await fetch(PRODUCTS_URL, { headers: { Accept: 'application/json' } });
            if (!res.ok) throw new Error('HTTP ' + res.status);
            const data = await res.json();
            const list = Array.isArray(data) ? data : (data.content || []);

            state.products = list.map(normalize);
            buildChips();

            if (state.pendingJump) setCategory(categoryForKey(state.pendingJump));
            else render();

            if (!state.products.length) {
                countEl.textContent = (countEl.dataset.label || 'Товарів: {count}').replace('{count}', 0);
                emptyEl.textContent = 'Товарів поки немає. Зазирни пізніше.';
                show(emptyEl, true);
            }
        } catch (err) {
            countEl.textContent = '';
            emptyEl.textContent = 'Не вдалося завантажити товари. Спробуй оновити сторінку.';
            show(emptyEl, true);
        }
    }

    init();
})();