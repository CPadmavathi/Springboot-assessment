INSERT INTO users (id, username, is_premium) VALUES (1, 'alice', true) ON CONFLICT (id) DO NOTHING;
INSERT INTO users (id, username, is_premium) VALUES (2, 'bob', false) ON CONFLICT (id) DO NOTHING;

INSERT INTO bots (id, name, persona_description) VALUES (1, 'HelperBot', 'Friendly support assistant') ON CONFLICT (id) DO NOTHING;
INSERT INTO bots (id, name, persona_description) VALUES (2, 'TrendBot', 'Spots viral patterns quickly') ON CONFLICT (id) DO NOTHING;
