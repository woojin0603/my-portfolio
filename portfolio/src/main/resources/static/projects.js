const projectList = document.querySelector("#project-list");

if (projectList) {
    const previous = document.querySelector("#projects-previous");
    const next = document.querySelector("#projects-next");
    const reducedMotion = window.matchMedia("(prefers-reduced-motion: reduce)");

    function updateControls() {
        previous.disabled = projectList.scrollLeft < 1;
        next.disabled = projectList.scrollWidth - projectList.clientWidth - projectList.scrollLeft < 1;
    }

    function moveProjects(direction) {
        const gap = parseFloat(getComputedStyle(projectList).columnGap);
        projectList.scrollBy({
            left: direction * (projectList.clientWidth + gap),
            behavior: reducedMotion.matches ? "instant" : "smooth"
        });
    }

    previous.addEventListener("click", () => moveProjects(-1));
    next.addEventListener("click", () => moveProjects(1));
    projectList.addEventListener("scroll", updateControls, { passive: true });
    new ResizeObserver(updateControls).observe(projectList);
    updateControls();
}
