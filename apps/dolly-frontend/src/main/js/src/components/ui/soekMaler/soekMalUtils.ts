export const fjernTommeVerdier = (request: any) => {
	for (const key of Object.keys(request)) {
		if (request[key] === '' || request[key] === null || request[key] === undefined) {
			delete request[key]
		} else if (typeof request[key] === 'object' && !(request[key] instanceof Date)) {
			request[key] = fjernTommeVerdier(request[key])
			if (Object.keys(request[key]).length === 0) {
				delete request[key]
			}
		}
	}
	return Array.isArray(request) ? request.filter((val) => val) : request
}
