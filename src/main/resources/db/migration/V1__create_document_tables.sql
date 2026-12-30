CREATE TABLE cards (
    id TEXT PRIMARY KEY,
    data JSONB NOT NULL
);

CREATE TABLE players (
    id TEXT PRIMARY KEY,
    data JSONB NOT NULL
);

CREATE TABLE games (
    id TEXT PRIMARY KEY,
    data JSONB NOT NULL
);

CREATE INDEX idx_cards_type ON cards ((data->>'type'));
CREATE INDEX idx_cards_belt_level ON cards ((data->>'beltLevel'));
CREATE INDEX idx_cards_is_active ON cards ((data->>'isActive'));

CREATE INDEX idx_players_username ON players ((data->>'username'));
CREATE INDEX idx_players_email ON players ((data->>'email'));
CREATE INDEX idx_players_is_active ON players ((data->>'isActive'));

CREATE INDEX idx_games_status ON games ((data->>'status'));
CREATE INDEX idx_games_player1_id ON games ((data->>'player1Id'));
CREATE INDEX idx_games_player2_id ON games ((data->>'player2Id'));
CREATE INDEX idx_games_winner_id ON games ((data->>'winnerId'));
