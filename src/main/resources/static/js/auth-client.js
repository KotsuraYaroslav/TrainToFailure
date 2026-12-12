document.addEventListener("DOMContentLoaded", () => {
    const form = document.querySelector("[data-auth-form]");
    if (!form) return;

    const statusEl = form.querySelector("[data-auth-status]");
    const mode = form.dataset.authMode;
    const endpoint =
        form.dataset.authEndpoint ||
        (mode === "register" ? "/user/register" : "/user/login");

    form.addEventListener("submit", async (e) => {
        e.preventDefault();

        if (statusEl) statusEl.textContent = "Виконується запит...";

        const raw = Object.fromEntries(new FormData(form).entries());

        if (mode === "register" && raw.password !== raw.confirmPassword) {
            if (statusEl) statusEl.textContent = "Паролі не збігаються.";
            return;
        }

        const payload =
            mode === "register"
                ? {
                    name: raw.name,
                    surname: raw.surname,
                    email: raw.email,
                    password: raw.password,
                    adress: raw.adress,
                }
                : {
                    email: raw.email,
                    password: raw.password,
                };

        try {
            const res = await fetch(endpoint, {
                method: "POST",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify(payload),
            });

            const data = await res.json().catch(() => ({}));
            if (!res.ok) {
                if (statusEl) {
                    statusEl.textContent = data.message || `Помилка (${res.status}).`;
                }
                return;
            }

            if (data.token) localStorage.setItem("accessToken", data.token);
            if (data.refreshToken) localStorage.setItem("refreshToken", data.refreshToken);

            window.location.href = mode === "register" ? "/login" : "/account";
        } catch {
            if (statusEl) statusEl.textContent = "Помилка з'єднання з сервером.";
        }
    });
});