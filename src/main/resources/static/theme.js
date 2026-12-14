(() => {
    const key = 'resume-lens.theme';
    const system = matchMedia('(prefers-color-scheme: dark)');
    let preference = 'system';
    try {
        const saved = localStorage.getItem(key);
        if (saved === 'dark' || saved === 'light') preference = saved;
    } catch {
        preference = 'system';
    }

    function applyTheme() {
        const dark = preference === 'dark' || (preference === 'system' && system.matches);
        document.documentElement.dataset.theme = dark ? 'dark' : 'light';
    }

    applyTheme();
    system.addEventListener('change', applyTheme);
    document.addEventListener('DOMContentLoaded', () => {
        const controls = document.querySelector('.themes');
        controls.querySelector(`[value="${preference}"]`).checked = true;
        controls.addEventListener('change', event => {
            preference = event.target.value;
            applyTheme();
            try {
                localStorage.setItem(key, preference);
            } catch {
                return;
            }
        });
    });
})();
