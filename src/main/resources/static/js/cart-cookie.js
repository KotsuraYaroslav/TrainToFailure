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