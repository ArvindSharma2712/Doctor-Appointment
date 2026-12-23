/**
 * Stable click-to-toggle behavior for the profile dropdown menu.
 * - First click opens the menu and keeps it visible.
 * - Second click closes it.
 * - Clicking outside closes it.
 */
(function () {
    document.addEventListener('DOMContentLoaded', function () {
        const containers = document.querySelectorAll('.profile-dropdown-container');
        if (!containers.length) return;

        containers.forEach(function (container) {
            container.addEventListener('click', function (e) {
                // Allow clicking inside menu links normally
                if (e.target.closest('.profile-dropdown-menu')) {
                    return;
                }
                e.stopPropagation();
                const wasOpen = container.classList.contains('open');
                containers.forEach(function (c) { c.classList.remove('open'); });
                if (!wasOpen) {
                    container.classList.add('open');
                }
            });
        });

        document.addEventListener('click', function () {
            containers.forEach(function (c) { c.classList.remove('open'); });
        });
    });
})();
