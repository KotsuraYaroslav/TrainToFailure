(function () {
    const params = new URLSearchParams(window.location.search);
    const id = params.get('id');

    const nameEl = document.querySelector('[data-product-name]');
    const priceEl = document.querySelector('[data-product-price]');
    const descEl = document.querySelector('[data-product-description]');
    const categoryEl = document.querySelector('[data-product-category]');
    const imageEl = document.querySelector('[data-product-image]');
    const breadcrumbEl = document.querySelector('[data-product-breadcrumb]');
    const buyBtn = document.querySelector('[data-buy]');
    const feedbackEl = document.querySelector('[data-feedback]');

    function formatPrice(price) {
        if (price == null) return '';
        const num = Number(price);
        return Number.isNaN(num)
            ? String(price)
            : num.toLocaleString('uk-UA', { minimumFractionDigits: 0, maximumFractionDigits: 2 }) + ' ₴';
    }

    function resolveImageUrl(image) {
        if (!image) return 'media/logo.png';
        if (image.startsWith('http://') || image.startsWith('https://') || image.startsWith('/')) {
            return image;
        }
        return '/media/' + image;
    }

    function setFeedback(text, isError = false) {
        if (!feedbackEl) return;
        feedbackEl.textContent = text;
        feedbackEl.style.color = isError ? '#9b2c2c' : '#315d3c';
    }

    async function loadProduct() {
        if (!id) {
            setFeedback('Не вказано ID товару в адресі сторінки.', true);
            if (buyBtn) buyBtn.disabled = true;
            return;
        }

        try {
            const res = await fetch(`/products/${encodeURIComponent(id)}`);
            if (!res.ok) {
                throw new Error(`HTTP ${res.status}`);
            }
            const product = await res.json();

            const title = product.name || 'Товар';
            document.title = `${title} — TrainToFailure`;

            if (nameEl) nameEl.textContent = title;
            if (breadcrumbEl) breadcrumbEl.textContent = title;
            if (priceEl) priceEl.textContent = formatPrice(product.price);
            if (descEl) descEl.textContent = product.description || '';

            const categoryName =
                typeof product.category === 'string'
                    ? product.category
                    : product.category?.name;
            if (categoryEl && categoryName) {
                categoryEl.textContent = categoryName;
            }

            if (imageEl) {
                const imgSrc = resolveImageUrl(product.image);
                imageEl.src = imgSrc;
                imageEl.alt = title;
            }

            if (buyBtn) {
                if (typeof product.stockQuantity === 'number' && product.stockQuantity <= 0) {
                    buyBtn.disabled = true;
                    buyBtn.textContent = 'Немає в наявності';
                } else {
                    buyBtn.disabled = false;
                    buyBtn.dataset.productId = product.id;
                }
            }
        } catch (err) {
            console.error('Failed to load product:', err);
            setFeedback('Не вдалося завантажити дані товару.', true);
            if (buyBtn) buyBtn.disabled = true;
        }
    }

    if (buyBtn) {
        buyBtn.addEventListener('click', () => {
            const productId = Number(buyBtn.dataset.productId || id);
            if (!productId) return;

            if (typeof window.addToCartCookie === 'function') {
                window.addToCartCookie(productId, 1);
            }
            setFeedback('Товар додано в кошик.');
        });
    }

    loadProduct();
})();