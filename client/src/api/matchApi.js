import api from './index';

export const matchApi = {
    async getStudentMatches() {
        const response = await api.get('/student/matches/list');
        return response?.data?.data || [];
    },
    async updateStudentMatchStatus(matchId, payload) {
        await api.put(`/student/matches/${matchId}/status`, payload);
    },
    async getMatchCandidates(keyword = '') {
        const response = await api.get('/student/matches/candidates', {
            params: { keyword: keyword || undefined }
        });
        return response?.data?.data || [];
    },
    async createStudentMatch(payload) {
        await api.post('/student/matches/create', payload);
    },
    async getStudentRecommendations() {
        const response = await api.get('/student/matches/recommendations');
        return response?.data?.data || [];
    }
};

