const sections = Array.from(document.querySelectorAll(".sidebar-nav [data-section]"), link => ({
    link,
    section: document.getElementById(link.dataset.section)
})).filter(item => item.section);

function updateActiveSection() {
    const marker = window.innerHeight * 0.3;
    let active = sections[0];
    for (const item of sections) {
        const heading = item.section.querySelector("h2");
        if ((heading ?? item.section).getBoundingClientRect().top <= marker) active = item;
    }
    const root = document.documentElement;
    if (window.scrollY > 0 && root.scrollHeight - window.innerHeight - window.scrollY <= 2) {
        active = sections.at(-1);
    }
    for (const item of sections) {
        if (item === active) item.link.setAttribute("aria-current", "location");
        else item.link.removeAttribute("aria-current");
    }
}

let frame;
function scheduleUpdate() {
    if (frame !== undefined) return;
    frame = requestAnimationFrame(() => {
        frame = undefined;
        updateActiveSection();
    });
}

window.addEventListener("scroll", scheduleUpdate, {passive: true});
window.addEventListener("resize", scheduleUpdate);
window.addEventListener("load", scheduleUpdate);
window.addEventListener("pageshow", scheduleUpdate);
scheduleUpdate();
