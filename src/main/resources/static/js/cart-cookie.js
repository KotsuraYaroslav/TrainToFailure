const CART_COOKIE = 'ttf_cart';

function getCartCookie() {
    const match = document.cookie
        .split('; ')
        .find((row) => row.startsWith(CART_COOKIE + '='));
    if (!match) return [];
    try {
        const parsed = JSON.parse(decodeURIComponent(match.split('=').slice(1).join('=')));
        return Array.isArray(parsed) ? parsed : [];
    } catch (e) {
        return [];
    }
}

function setCartCookie(items, days = 7) {
    const maxAge = days * 24 * 60 * 60;
    document.cookie = `${CART_COOKIE}=${encodeURIComponent(JSON.stringify(items))}; path=/; max-age=${maxAge}; SameSite=Lax`;
}

function addToCartCookie(productId, quantity = 1) {
    const cart = getCartCookie();
    const existing = cart.find((item) => Number(item.productId) === Number(productId));
    if (existing) {
        existing.quantity += quantity;
    } else {
        cart.push({ productId: Number(productId), quantity: Number(quantity) });
    }
    setCartCookie(cart);
    return cart;
}

function removeFromCartCookie(productId) {
    const updated = getCartCookie().filter((item) => Number(item.productId) !== Number(productId));
    setCartCookie(updated);
    return updated;
}

function clearCartCookie() {
    document.cookie = `${CART_COOKIE}=; path=/; max-age=0; SameSite=Lax`;
}

function setCartItemQuantity(productId, quantity) {
    const id = Number(productId);
    const qty = Number(quantity);
    if (!id) return getCartCookie();
    if (qty <= 0) return removeFromCartCookie(id);

    const updated = getCartCookie().map((item) =>
        Number(item.productId) === id ? { ...item, quantity: qty } : item
    );
    setCartCookie(updated);
    return updated;
}

function updateCartBadge() {
    const total = getCartCookie().reduce((sum, item) => sum + (Number(item.quantity) || 0), 0);
    document.querySelectorAll('.cart-count, [data-cart-count]').forEach((el) => {
        el.textContent = String(total);
    });
}