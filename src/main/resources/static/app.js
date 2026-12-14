const byId = id => document.getElementById(id);
const api = '/api/resume-analyses';
const form = byId('analysis');
form.onchange = () => {
    byId('paste').hidden = byId('source').value !== 'paste';
    byId('upload').hidden = !byId('paste').hidden;
    byId('jobLabel').hidden = byId('mode').value !== 'HR';
};
function append(parent, tag, text) {
    const node = document.createElement(tag);
    node.textContent = text;
    parent.append(node);
    return node;
}
function display(item) {
    const card = append(byId('results'), 'article', '');
    append(card, 'h2', item.source);
    if (item.error) return append(card, 'strong', `${item.error.code} · ${item.error.message}`);
    const basics = item.basics;
    append(card, 'p', [basics.name, basics.education, basics.major].join(' / '));
    append(card, 'p', `技能：${basics.skills.join('、') || '【未提及】'}`);
    append(card, 'p', `项目：${basics.projectNames.join('、') || '【未提及】'}`);
    if (item.hrReview) {
        for (const [key, label] of Object.entries({strengths:'优势', gaps:'短板', fitSuggestions:'岗位适配建议'})) {
            append(card, 'b', label);
            const reviews = item.hrReview[key];
            if (!reviews.length) append(card, 'p', '【未提及】');
            for (const review of reviews) {
                append(card, 'p', review.comment);
                append(card, 'blockquote', review.evidence.join('；') || '无依据');
            }
        }
    }
    const details = append(card, 'details', '');
    append(details, 'summary', '查看原文依据');
    append(details, 'pre', JSON.stringify(basics.evidence, null, 2));
}
form.onsubmit = async event => {
    event.preventDefault();
    const button = form.querySelector('button');
    button.disabled = true;
    byId('results').replaceChildren();
    byId('download').hidden = true;
    byId('status').textContent = '正在分析…';
    const mode = byId('mode').value;
    const jobDescription = mode === 'HR' ? byId('job').value : '';
    const batch = byId('source').value === 'files';
    const request = {method: 'POST'};
    if (batch) {
        request.body = new FormData();
        request.body.append('mode', mode);
        request.body.append('jobDescription', jobDescription);
        for (const file of byId('files').files) request.body.append('files', file);
    } else {
        request.headers = {'Content-Type':'application/json'};
        request.body = JSON.stringify({mode, jobDescription, text:byId('resume').value});
    }
    try {
        const response = await fetch(api + (batch ? '/batch' : ''), request);
        const data = await response.json();
        if (!response.ok) throw new Error(data.message || '分析失败');
        data.items.forEach(display);
        byId('status').textContent = `共 ${data.items.length} 份 · 失败 ${data.items.filter(item => item.error).length} 份`;
        byId('download').href = `${api}/${data.analysisId}/export`;
        byId('download').hidden = false;
    } catch (error) {
        byId('status').textContent = error.message;
    } finally {
        button.disabled = false;
    }
};
