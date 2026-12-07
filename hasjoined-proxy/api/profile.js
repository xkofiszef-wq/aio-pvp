// Pośrednik do nick -> UUID (api.mojang.com też odrzuca zapytania z Cloudflare). Ten sam klucz co hasjoined.
module.exports = async (req, res) => {
	const key = process.env.PROXY_KEY;
	if (!key || req.headers["x-key"] !== key) {
		return res.status(401).send("unauthorized");
	}

	const { name } = req.query;
	if (!/^[A-Za-z0-9_]{1,16}$/.test(name ?? "")) {
		return res.status(400).send("bad request");
	}

	try {
		const answer = await fetch(`https://api.mojang.com/users/profiles/minecraft/${encodeURIComponent(name)}`);
		res.status(answer.status).send(answer.status === 200 ? await answer.text() : "");
	} catch {
		res.status(502).send("");
	}
};
