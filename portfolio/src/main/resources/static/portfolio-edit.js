const editorPage = document.querySelector("#editor-page");
const base = editorPage.dataset.editorUrl;

async function request(path, options) {
    const response = await fetch(base + path, {cache: "no-store", ...options});
    if (!response.ok) {
        const error = await response.json().catch(() => ({}));
        throw new Error(error.message || ("요청에 실패했습니다 (" + response.status + ")."));
    }
    return response;
}

function element(tag, text) {
    const node = document.createElement(tag);
    if (text) node.textContent = text;
    return node;
}

function button(text) {
    const node = element("button", text);
    node.type = "button";
    node.className = "button";
    return node;
}

const catalog = [
    "Java", "Spring Boot", "Spring Framework", "Spring MVC", "Spring Security", "Spring Data JPA",
    "Spring WebFlux", "Spring Batch", "Spring Cloud", "Spring Actuator", "Hibernate", "Querydsl", "JDBC",
    "Kotlin", "Python", "Django", "FastAPI", "JavaScript", "TypeScript", "React", "Vite", "PWA",
    "Next.js", "Vue", "Angular", "Svelte", "Node.js", "Express", "HTML", "CSS", "Tailwind CSS", "Thymeleaf", "Leaflet",
    "Go", "Rust", "C", "C++", "C#", "Swift", "PHP", "Ruby", "Dart", "Scala", "R", "Lua", "Groovy", "Elixir",
    "MySQL", "TiDB", "H2", "MongoDB", "Oracle", "PostgreSQL", "SQLite", "Redis", "Elasticsearch",
    "Jsoup", "PDFBox", "Firebase Cloud Messaging", "Spring Mail", "SMTP",
    "Docker", "Docker Compose", "Caddy", "Kubernetes", "Git", "GitHub", "GitHub Actions", "Jenkins",
    "AWS", "Azure", "Google Cloud", "Oracle Cloud Infrastructure (OCI)", "Linux", "Bash",
    "SQL Server", "MariaDB", "DynamoDB", "Neo4j", "Cassandra", "Supabase", "Firestore",
    "Flask", "NestJS", "Laravel", "Rails", ".NET", "ASP.NET Core", "REST API", "GraphQL", "gRPC",
    "Apache Kafka", "RabbitMQ", "Apache Tomcat", "Nginx",
    "Flutter", "Android", "Android WebView", "React Native", "Redux", "Bootstrap", "Sass", "Webpack", "Storybook", "Nuxt",
    "Maven", "Gradle", "JUnit 5", "Playwright", "Jest", "Selenium", "Postman",
    "Terraform", "GitLab", "Grafana", "Prometheus"
];

function skillField(value, asList, set, caption) {
    let skills = asList ? [...(value ?? [])] : (value ?? "").split(/[·,|\r\n]+/).map(s => s.trim()).filter(Boolean);
    const root = element("div");
    const list = element("div");
    list.className = "project-skills";
    function refresh() {
        list.replaceChildren(...skills.map((skill, index) => {
            const remove = button(skill + " ×");
            remove.setAttribute("aria-label", skill + " 제거");
            remove.onclick = () => {
                skills.splice(index, 1);
                refresh();
            };
            return remove;
        }));
        set(asList ? [...skills] : skills.join(" · "));
    }
    const add = button("기술 추가");
    add.onclick = () => {
        const picker = document.querySelector("#skill-picker");
        const options = picker.querySelector("select");
        const custom = picker.querySelector("#custom-skill");
        const search = picker.querySelector("#skill-search");
        function showOptions() {
            const matched = catalog.filter(skill => skill.toLowerCase().includes(search.value.trim().toLowerCase()));
            options.replaceChildren(new Option(matched.length ? "기술 선택" : "검색 결과 없음", ""),
                ...matched.map(skill => new Option(skill)));
        }
        search.value = "";
        search.oninput = showOptions;
        showOptions();
        custom.value = "";
        picker.returnValue = "";
        picker.onclose = () => {
            const chosen = custom.value.trim() || options.value;
            if (picker.returnValue === "add" && chosen &&
                !skills.some(existing => existing.toLowerCase() === chosen.toLowerCase())) {
                skills.push(chosen);
                refresh();
            }
        };
        picker.showModal();
    };
    const heading = element("div");
    heading.className = "editor-skill-heading";
    heading.append(caption, add);
    root.append(heading, list);
    refresh();
    return root;
}

function dateField(value, set, { firstYear = 1900, monthOnly = false } = {}) {
    const root = element("div");
    root.className = "date-fields";
    const parts = /^(\d{4})[.\-/]?(\d{1,2})?[.\-/]?(\d{1,2})?$/.exec(value ?? "");
    const savedYear = Number(parts?.[1] ?? 0);
    const lastYear = Math.max(new Date().getFullYear(), savedYear);
    const years = Array.from({length: lastYear - firstYear + 1}, (_, i) =>
        String(firstYear === 2000 ? firstYear + i : lastYear - i));
    if (savedYear && savedYear < firstYear) years.push(String(savedYear));
    const year = select("연", years, parts?.[1]);
    const month = select("월", numbers(12), padded(parts?.[2]));
    const day = select("일", numbers(31), padded(parts?.[3]));
    function refresh(update) {
        const selected = day.value;
        const lastDay = month.value ? new Date(Number(year.value) || 2000, Number(month.value), 0).getDate() : 31;
        day.replaceChildren(new Option("일", ""), ...numbers(lastDay).map(n => new Option(n)));
        day.value = Number(selected) <= lastDay ? selected : "";
        month.disabled = !year.value;
        day.disabled = monthOnly || month.disabled || !month.value;
        if (update) set([year.value, month.disabled ? "" : month.value, day.disabled ? "" : day.value].filter(Boolean).join("-"));
    }
    root.append(year, month);
    if (!monthOnly) root.append(day);
    [year, month, day].forEach(node => node.onchange = () => refresh(true));
    refresh(false);
    return root;
}

function padded(value) { return value ? value.padStart(2, "0") : ""; }
function numbers(count) { return Array.from({length: count}, (_, i) => padded(String(i + 1))); }
function select(label, values, current) {
    const node = element("select");
    node.setAttribute("aria-label", label);
    node.append(new Option(label, ""), ...values.map(value => new Option(value)));
    node.value = current || "";
    return node;
}

function uploadField(value, kind, set) {
    const root = element("div");
    const input = element("input");
    input.type = "file";
    input.accept = kind === "photo" ? ".png,.jpg,.jpeg" : ".md,.txt,.pdf,.png,.jpg,.jpeg";
    const status = element("span", value ? "기존 파일 있음" : "");
    input.onchange = () => {
        const file = input.files[0];
        if (file) {
            set({file, kind});
            status.textContent = file.name + " · 저장 시 업로드";
        }
    };
    root.append(input, status);
    return root;
}

function field(data, key, label, type = "text") {
    const root = element("div");
    const caption = element("span", label);
    root.className = "editor-field";
    const set = value => { data[key] = value; };
    if (type === "skills") {
        root.append(skillField(data[key], key === "skills", set, caption));
        return root;
    }
    root.append(caption);
    if (type === "checkbox") {
        const checkbox = element("input");
        checkbox.type = "checkbox";
        checkbox.checked = data[key] === true;
        checkbox.onchange = () => set(checkbox.checked);
        const choice = element("label");
        choice.className = "editor-checkbox";
        choice.append(checkbox, caption);
        root.replaceChildren(choice);
        return root;
    }
    if (type === "photo" || type === "overview") root.append(uploadField(data[key], type, set));
    else if (type === "date") root.append(dateField(data[key], set));
    else if (type === "degree") {
        const choices = ["전문학사", "학사", "석사", "박사", "기타"];
        if (data[key] && !choices.includes(data[key])) choices.push(data[key]);
        const input = select(label, choices, data[key]);
        input.onchange = () => set(input.value);
        root.append(input);
    }
    else {
        const input = element(type === "textarea" ? "textarea" : "input");
        if (type === "email") input.type = "email";
        if (type === "deployment-url") {
            input.type = "url";
            input.placeholder = "https://example.com/";
            input.pattern = "https?://.+";
        }
        if (type === "repository-url") {
            input.type = "url";
            input.placeholder = "https://github.com/owner/repository";
            input.pattern = "https://github[.]com/[A-Za-z0-9\\-]+/[A-Za-z0-9_.\\-]+/?";
            input.title = "https://github.com/으로 시작하는 GitHub 저장소 주소";
        }
        input.value = data[key] ?? "";
        input.required = key === "name" || key === "title" || (key === "major" && !data.program);
        input.setAttribute("aria-label", label);
        input.oninput = () => set(input.value);
        root.append(input);
    }
    return root;
}

function troubleshootingEditor(project) {
    const cases = project.troubleshootingCases ??= [];
    const section = element("section");
    section.className = "editor-troubleshooting";
    const heading = element("div");
    heading.className = "editor-troubleshooting-heading";
    const add = button("사례 추가");
    heading.append(element("h3", "Troubleshooting"), add);
    const list = element("div");
    list.className = "editor-troubleshooting-list";

    function append(entry) {
        const card = element("div");
        card.className = "editor-troubleshooting-card";
        const title = field(entry, "title", "사례 제목");
        const problem = field(entry, "problem", "문제", "textarea");
        const solution = field(entry, "solution", "해결", "textarea");
        problem.querySelector("textarea").required = true;
        solution.querySelector("textarea").required = true;
        const remove = button("사례 삭제");
        remove.onclick = () => {
            cases.splice(cases.indexOf(entry), 1);
            card.remove();
            add.focus();
        };
        card.append(title, problem, solution, remove);
        list.append(card);
        return title.querySelector("input");
    }

    cases.forEach(append);
    add.onclick = () => {
        const entry = {title: "", problem: "", solution: ""};
        cases.push(entry);
        append(entry).focus();
    };
    section.append(heading, list);
    return section;
}

const fields = {
    projects: [["title","프로젝트명"],["description","설명","textarea"],
        ["repository","저장소(GitHub 링크)","repository-url"],["deploymentUrl","배포 URL","deployment-url"],
        ["overviewFile","개요 파일","overview"],
        ["teamProject","팀 프로젝트","checkbox"],["skills","사용 기술","skills"]],
    certificates: [["name","자격증명"],["issuer","발급기관"],["acquired","취득일","date"]],
    careers: [["organization","직장명"],["title","직무"],["description","담당 업무","textarea"]],
    education: [["degree","학위","degree"],["major","전공"],["school","학교명"]],
    activities: [["title","활동명"],["organization","기관명"],["period","활동 기간"],["description","활동 내용","textarea"]]
};

function populateLegacyEducation(row) {
    if (row.degree || row.major || !row.program) return;
    const degree = /^(.*?)(?:\s*[·/]\s*|\s+|^)(전문학사|학사|석사|박사)$/.exec(row.program.trim());
    row.major = degree ? degree[1] : row.program;
    row.degree = degree ? degree[2] : "";
}

function periodField(row, education) {
    let [start = "", end = ""] = (row.period ?? "").split(/\s*[~–]\s*/, 2);
    const activity = education ? "재학" : "재직";
    const ongoingText = activity + "중";
    const options = {firstYear: 2000, monthOnly: education};
    const root = element("div");
    root.className = "editor-field";
    const checkbox = element("input");
    checkbox.type = "checkbox";
    checkbox.checked = end.replace(/\s/g, "") === ongoingText;
    if (checkbox.checked) end = "";
    const update = () => {
        const finish = checkbox.checked ? ongoingText : end;
        row.period = finish ? start + " ~ " + finish : start;
    };
    const caption = element("div");
    caption.className = "period-end-heading";
    const label = element("label");
    label.append(checkbox, element("span", ongoingText));
    caption.append(element("span", activity + " 종료"), label);
    const endDate = element("fieldset");
    endDate.className = "period-end-date";
    endDate.setAttribute("aria-label", activity + " 종료일");
    endDate.append(dateField(end, value => { end = value; update(); }, options));
    endDate.disabled = checkbox.checked;
    checkbox.onchange = () => {
        endDate.disabled = checkbox.checked;
        update();
    };
    root.append(element("span", activity + " 시작"),
        dateField(start, value => { start = value; update(); }, options), caption, endDate);
    if (row.period) root.append(element("small", "기존 기간: " + row.period));
    return root;
}

async function upload(data, key) {
    const pending = data[key];
    if (!pending?.file) return;
    const body = new FormData();
    body.append("file", pending.file);
    body.append("kind", pending.kind);
    const response = await request("/upload", {method: "POST", headers: {"X-Portfolio-Edit": "true"}, body});
    data[key] = (await response.json()).path;
}

async function setupEditor() {
    if (!base) throw new Error("편집 페이지를 새로고침해 주세요.");
    const response = await request("/content");
    const content = await response.json();
    const loadStatus = document.querySelector("#editor-load-status");
    const form = document.querySelector("#portfolio-form");
    const status = document.querySelector("#editor-status");
    const profile = document.querySelector("#profile-editor");
    const profileFields = [["name","이름"],["introduction","소개","textarea"],["photo","프로필 사진","photo"],
        ["email","이메일","email"],["githubUsername","GitHub 주소 또는 사용자명"],["skillsSummary","기술 스택","skills"]];
    profile.append(...profileFields.map(definition => field(content, ...definition)));

    for (const [section, definitions] of Object.entries(fields)) {
        content[section] ??= [];
        const root = document.getElementById(section + "-editor");
        const rowControls = new Map();
        function updatePositions() {
            content[section].forEach((row, index) => {
                const controls = rowControls.get(row);
                controls.up.disabled = index === 0;
                controls.down.disabled = index === content[section].length - 1;
            });
        }
        function append(row) {
            if (section === "education") populateLegacyEducation(row);
            if (section === "projects" && /^[A-Za-z0-9-]+\/[A-Za-z0-9_.-]+$/.test(row.repository ?? "")) {
                row.repository = "https://github.com/" + row.repository;
            }
            const article = element("div");
            article.className = "editor-row";
            const grid = element("div");
            grid.className = "editor-grid";
            grid.append(...definitions.map(definition => field(row, ...definition)));
            if (section === "careers" || section === "education") {
                grid.append(periodField(row, section === "education"));
            }
            const remove = button("삭제");
            const up = button("↑ 위로");
            const down = button("↓ 아래로");
            const controls = element("div");
            controls.className = "editor-row-controls";
            function move(direction) {
                const rows = content[section];
                const index = rows.indexOf(row);
                const next = index + direction;
                if (next < 0 || next >= rows.length) return;
                const neighbor = root.children[next];
                if (direction < 0) root.insertBefore(article, neighbor);
                else root.insertBefore(neighbor, article);
                [rows[index], rows[next]] = [rows[next], rows[index]];
                updatePositions();
                const preferred = direction < 0 ? up : down;
                (preferred.disabled ? (direction < 0 ? down : up) : preferred).focus();
                status.textContent = "항목 순서를 변경했습니다. 변경사항을 저장해 주세요.";
            }
            up.onclick = () => move(-1);
            down.onclick = () => move(1);
            remove.onclick = () => {
                content[section].splice(content[section].indexOf(row), 1);
                rowControls.delete(row);
                article.remove();
                updatePositions();
            };
            rowControls.set(row, {up, down});
            controls.append(up, down, remove);
            article.append(grid);
            if (section === "projects") article.append(troubleshootingEditor(row));
            article.append(controls);
            root.append(article);
        }
        content[section].forEach(append);
        updatePositions();
        document.querySelector('[data-add="' + section + '"]').onclick = () => {
            const row = {};
            content[section].push(row);
            append(row);
            updatePositions();
        };
    }

    form.hidden = false;
    loadStatus.hidden = true;
    form.onsubmit = async event => {
        event.preventDefault();
        const fieldsets = [...form.querySelectorAll(":scope > fieldset")];
        const submit = form.querySelector('[type="submit"]');
        submit.disabled = true;
        fieldsets.forEach(node => { node.disabled = true; });
        status.textContent = "저장 중…";
        try {
            await upload(content, "photo");
            for (const project of content.projects) await upload(project, "overviewFile");
            await request("/content", {
                method: "PUT",
                headers: {"Content-Type": "application/json", "X-Portfolio-Edit": "true"},
                body: JSON.stringify(content)
            });
            location.assign(editorPage.dataset.homeUrl);
        } catch (error) {
            status.textContent = error.message;
        } finally {
            submit.disabled = false;
            fieldsets.forEach(node => { node.disabled = false; });
        }
    };
}

if (editorPage) setupEditor().catch(error => {
    document.querySelector("#editor-load-status").textContent =
        "편집 항목을 불러오지 못했습니다. " + error.message;
});
