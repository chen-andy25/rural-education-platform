const BAD_WORDS = [
    '傻瓜', '笨蛋', '白痴', '蠢货', '滚', '去死', '垃圾',
    '猪头', '脑残', '傻逼', '操', '他妈的', '妈的', '靠',
    '卧槽', '尼玛', 'TMD', 'CNM', 'SB', 'MD', '傻b',
    '煞笔', '二货', '弱智', '神经病', '脑瘫', '废物'
];

const MASK_CHAR = '*';

export function moderateText(text) {
    if (!text || typeof text !== 'string') return text;
    let result = text;
    BAD_WORDS.forEach((word) => {
        const regex = new RegExp(word, 'gi');
        result = result.replace(regex, (match) => MASK_CHAR.repeat(match.length));
    });
    return result;
}

export function checkHasBadWords(text) {
    if (!text || typeof text !== 'string') return false;
    const lowerText = text.toLowerCase();
    return BAD_WORDS.some((word) => lowerText.includes(word.toLowerCase()));
}

export function getModerationWarning() {
    return '消息包含不文明用语，已自动屏蔽。请使用文明用语交流。';
}
