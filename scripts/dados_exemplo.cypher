MERGE (a:Estudante {id:'ana'})   SET a.nome='Ana',   a.curso='ADS';
MERGE (p:Estudante {id:'pedro'}) SET p.nome='Pedro', p.curso='ADS';
MERGE (c:Estudante {id:'carol'}) SET c.nome='Carol', c.curso='SI';
MERGE (m:Estudante {id:'marcio'}) SET m.nome='Marcio', m.curso='CC';

MATCH (a:Estudante {id:'ana'}),   (b:Estudante {id:'pedro'})  MERGE (a)-[:AMIGO_DE]-(b);
MATCH (a:Estudante {id:'pedro'}), (b:Estudante {id:'carol'})  MERGE (a)-[:AMIGO_DE]-(b);
MATCH (a:Estudante {id:'ana'}),   (b:Estudante {id:'marcio'}) MERGE (a)-[:AMIGO_DE]-(b);
