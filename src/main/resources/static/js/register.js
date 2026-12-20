(function () {
    const form = document.querySelector('[data-auth-mode="register"]');
    if (!form) return;

    const status = form.querySelector('[data-auth-status]');
    const submit = form.querySelector('button[type="submit"]');
    const registerUrl = form.dataset.authEndpoint || '/user/register';
    const loginUrl = '/user/login';

    function say(message, ok) {
        status.textContent = message;
        status.dataset.state = ok ? 'success' : 'error';
    }

    function postJson(url, body) {
        return fetch(url, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(body),
        });
    }

    async function autoLogin(email, password) {
        try {
            const res = await postJson(loginUrl, { email, password });
            if (!res.ok) return false;
            const data = await res.json();
            const access = data.token || data.accessToken;
            if (!access) return false;
            localStorage.setItem('accessToken', access);
            if (data.refreshToken) localStorage.setItem('refreshToken', data.refreshToken);
            return true;
        } catch (e) {
            return false;
        }
    }
    const NAME_REGEX = /^[A-Za-zА-Яа-яІіЇїЄєҐґ]+(?:[ '-][A-Za-zА-Яа-яІіЇїЄєҐґ]+)*$/;
    const EMAIL_REGEX = /^[A-Za-z][A-Za-z0-9._%+-]*@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$/;

    function validateRegisterFields({ name, surname, email }) {
        const cleanName = name.trim();
        const cleanSurname = surname.trim();
        const cleanEmail = email.trim().toLowerCase();

        if (!NAME_REGEX.test(cleanName)) {
            return "Ім'я може містити лише літери, пробіл або дефіс.";
        }
        if (!NAME_REGEX.test(cleanSurname)) {
            return "Прізвище може містити лише літери, пробіл або дефіс.";
        }
        if (!EMAIL_REGEX.test(cleanEmail)) {
            return "Введіть коректну електронну адресу (наприклад, name@example.com).";
        }
        return null;
    }

    form.addEventListener('submit', async (e) => {
        e.preventDefault();
        status.textContent = '';

        const fd = new FormData(form);
        const name = String(fd.get('name') || '').trim().replace(/\s+/g, ' ');
        const surname = String(fd.get('surname') || '').trim().replace(/\s+/g, ' ');
        const email = String(fd.get('email') || '').trim().toLowerCase();
        const password = String(fd.get('password') || '');
        const confirm = String(fd.get('confirmPassword') || '');
        const address = String(fd.get('address') || '').trim();

        if (!name) return say('Вкажи ім’я.', false);
        if (!surname) return say('Вкажи прізвище.', false);
        if (!address) return say('Вкажи адресу доставки.', false);
        if (password !== confirm) return say('Паролі не збігаються.', false);

        const fieldError = validateRegisterFields({ name, surname, email });
        if (fieldError) {
            return say(fieldError, false);
        }

        const payload = {
            name,
            surname,
            email,
            password,
            adress: address,
        };

        submit.disabled = true;
        try {
            const res = await postJson(registerUrl, payload);

            if (res.status === 409) return say('Цю пошту вже зареєстровано. Спробуй увійти.', false);
            if (res.status === 400) {
                const labels = { name: 'ім’я', surname: 'прізвище', email: 'пошта', password: 'пароль', adress: 'адреса' };
                let fields = [];
                try {
                    const body = await res.json();
                    fields = Object.keys(body.errors || {}).map((k) => labels[k] || k);
                } catch (err) { /* body is not JSON */ }
                return say(fields.length
                    ? 'Перевір поля: ' + fields.join(', ') + '.'
                    : 'Перевір дані: коректна пошта та пароль від 8 символів.', false);
            }
            if (!res.ok) {
                console.error('Register failed:', res.status, await res.text());
                return say('Помилка сервера (' + res.status + '). Спробуй пізніше.', false);
            }

            say('Профіль створено. Входимо…', true);
            window.location.href = (await autoLogin(email, password)) ? '/account' : '/login';
        } catch (err) {
            say('Немає з’єднання із сервером. Спробуй ще раз.', false);
        } finally {
            submit.disabled = false;
        }
    });
})();