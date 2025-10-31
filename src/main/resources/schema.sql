-- --------------------------
-- Drop existing tables if they exist (ensures clean init)
-- --------------------------
DROP TABLE IF EXISTS oauth2_authorization_consent;
DROP TABLE IF EXISTS oauth2_authorization;
DROP TABLE IF EXISTS oauth2_registered_client;
DROP TABLE IF EXISTS authorities;
DROP TABLE IF EXISTS users;

-- --------------------------
-- Official OAuth2 Registered Client (Spring Auth Server 1.5.1)
-- --------------------------
CREATE TABLE oauth2_registered_client (
  id VARCHAR(100) NOT NULL,
  client_id VARCHAR(100) NOT NULL,
  client_id_issued_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
  client_secret VARCHAR(200) NOT NULL,
  client_secret_expires_at TIMESTAMP DEFAULT NULL,
  client_name VARCHAR(200) NOT NULL,
  client_authentication_methods VARCHAR(1000) NOT NULL,
  authorization_grant_types VARCHAR(1000) NOT NULL,
  redirect_uris VARCHAR(1000) DEFAULT NULL,
  post_logout_redirect_uris VARCHAR(1000) DEFAULT NULL,
  scopes VARCHAR(1000) NOT NULL,
  client_settings VARCHAR(2000) NOT NULL,
  token_settings VARCHAR(2000) NOT NULL,
  PRIMARY KEY (id)
);

CREATE UNIQUE INDEX oauth2_registered_client_on_client_id ON oauth2_registered_client(client_id);

-- --------------------------
-- Custom Users table (for JdbcUserDetailsManager)
-- --------------------------
CREATE TABLE users (
  username VARCHAR(50) NOT NULL PRIMARY KEY,
  password VARCHAR(200) NOT NULL,
  enabled BOOLEAN NOT NULL
);

-- --------------------------
-- Custom Authorities table
-- --------------------------
CREATE TABLE authorities (
  username VARCHAR(50) NOT NULL,
  authority VARCHAR(50) NOT NULL,
  CONSTRAINT fk_authorities_users FOREIGN KEY(username) REFERENCES users(username)
);

CREATE UNIQUE INDEX ix_auth_username ON authorities (username, authority);

-- --------------------------
-- Official OAuth2 Authorization (Spring Auth Server 1.5.1)
-- --------------------------
CREATE TABLE oauth2_authorization (
  id VARCHAR(100) NOT NULL,
  registered_client_id VARCHAR(100) NOT NULL,
  principal_name VARCHAR(200) NOT NULL,
  authorization_grant_type VARCHAR(100) NOT NULL,
  authorized_scopes VARCHAR(1000) DEFAULT NULL,
  attributes TEXT DEFAULT NULL,
  state VARCHAR(500) DEFAULT NULL,
  authorization_code_value TEXT DEFAULT NULL,
  authorization_code_issued_at TIMESTAMP DEFAULT NULL,
  authorization_code_expires_at TIMESTAMP DEFAULT NULL,
  authorization_code_metadata TEXT DEFAULT NULL,
  access_token_value TEXT DEFAULT NULL,
  access_token_issued_at TIMESTAMP DEFAULT NULL,
  access_token_expires_at TIMESTAMP DEFAULT NULL,
  access_token_metadata TEXT DEFAULT NULL,
  access_token_type VARCHAR(100) DEFAULT NULL,
  access_token_scopes VARCHAR(1000) DEFAULT NULL,
  oidc_id_token_value TEXT DEFAULT NULL,
  oidc_id_token_issued_at TIMESTAMP DEFAULT NULL,
  oidc_id_token_expires_at TIMESTAMP DEFAULT NULL,
  oidc_id_token_metadata TEXT DEFAULT NULL,
  refresh_token_value TEXT DEFAULT NULL,
  refresh_token_issued_at TIMESTAMP DEFAULT NULL,
  refresh_token_expires_at TIMESTAMP DEFAULT NULL,
  refresh_token_metadata TEXT DEFAULT NULL,
  user_code_value TEXT DEFAULT NULL,
  user_code_issued_at TIMESTAMP DEFAULT NULL,
  user_code_expires_at TIMESTAMP DEFAULT NULL,
  user_code_metadata TEXT DEFAULT NULL,
  device_code_value TEXT DEFAULT NULL,
  device_code_issued_at TIMESTAMP DEFAULT NULL,
  device_code_expires_at TIMESTAMP DEFAULT NULL,
  device_code_metadata TEXT DEFAULT NULL,
  PRIMARY KEY (id)
);

CREATE INDEX oauth2_authorization_registered_client_id_idx ON oauth2_authorization (registered_client_id);
CREATE INDEX oauth2_authorization_principal_name_idx ON oauth2_authorization (principal_name);

-- --------------------------
-- Official OAuth2 Authorization Consent (Spring Auth Server 1.5.1)
-- --------------------------
CREATE TABLE oauth2_authorization_consent (
  registered_client_id VARCHAR(100) NOT NULL,
  principal_name VARCHAR(200) NOT NULL,
  authorities TEXT DEFAULT NULL,
  PRIMARY KEY (registered_client_id, principal_name)
);

