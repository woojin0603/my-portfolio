for (const gallery of document.querySelectorAll(".home-gallery")) {
    const section = gallery.closest("section");
    const heading = section.querySelector(".section-heading");
    const title = heading.querySelector("h2").textContent.trim();
    gallery.id = section.id + "-gallery";
    gallery.tabIndex = 0;
    gallery.setAttribute("role", "group");
    gallery.setAttribute("aria-label", title + " 목록");

    const controls = document.createElement("div");
    controls.className = "gallery-controls";
    const buttons = [-1, 1].map(direction => {
        const button = document.createElement("button");
        button.className = "button";
        button.type = "button";
        button.textContent = direction < 0 ? "←" : "→";
        button.setAttribute("aria-label", title + (direction < 0 ? " 이전 항목" : " 다음 항목"));
        button.setAttribute("aria-controls", gallery.id);
        button.addEventListener("click", () => {
            const card = gallery.firstElementChild;
            if (!card) return;
            const gap = parseFloat(getComputedStyle(gallery).columnGap) || 0;
            gallery.scrollBy({
                left: direction * (card.getBoundingClientRect().width + gap),
                behavior: matchMedia("(prefers-reduced-motion: reduce)").matches ? "instant" : "smooth"
            });
        });
        return button;
    });

    function updateControls() {
        const maximum = gallery.scrollWidth - gallery.clientWidth;
        controls.hidden = maximum <= 2;
        buttons[0].disabled = gallery.scrollLeft <= 2;
        buttons[1].disabled = gallery.scrollLeft >= maximum - 2;
    }

    controls.append(...buttons);
    heading.classList.add("gallery-heading");
    heading.insertBefore(controls, heading.querySelector(".section-detail-link"));
    gallery.addEventListener("scroll", updateControls, {passive: true});
    new ResizeObserver(updateControls).observe(gallery);
    updateControls();
}
