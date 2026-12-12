(function () {
    let token = null;
    try { token = localStorage.getItem('accessToken'); } catch (e) { /* storage blocked */ }
    if (!token) return;

    const path = window.location.pathname.replace(/\/+$/, '');
    if (path === '/login' || path === '/user/register') {
        window.location.replace('/account');
        return;
    }

    function updateLinks() {
        const label = document.documentElement.lang === 'uk' ? 'Профіль' : 'Account';
        document
            .querySelectorAll('.utility-account, .mobile-nav a')
            .forEach((a) => {
                const href = a.getAttribute('href') || '';
                if (!/\/login$/.test(href)) return;
                a.setAttribute('href', '/account');
                a.textContent = label;
            });
    }

    if (document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', updateLinks);
    } else {
        updateLinks();
    }
})();