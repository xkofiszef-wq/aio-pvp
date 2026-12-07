// Pośrednik do hasJoined: Mojang odrzuca te zapytania z serwerów Cloudflare (403), więc relay pyta o nie tutaj.
// Dostępny tylko z kluczem (nagłówek X-Key = zmienna PROXY_KEY), przyjmuje tylko nick i serverId o poprawnym kształcie.
module.exports = async (req, res) => {
	const key = process.env.PROXY_KEY;
	if (!key || req.headers["x-key"] !== key) {
		return res.status(401).send("unauthorized");
	}

	const { name, sid } = req.query;
	if (!/^[A-Za-z0-9_]{1,16}$/.test(name ?? "") || !/^[0-9a-f]{16,64}$/.test(sid ?? "")) {
		return res.status(400).send("bad request");
	}

	try {
		const answer = await fetch(`https://sessionserver.mojang.com/session/minecraft/hasJoined?username=${encodeURIComponent(name)}&serverId=${sid}`);
		res.status(answer.status).send(answer.status === 200 ? await answer.text() : "");
	} catch {
		res.status(502).send("");
	}
};
