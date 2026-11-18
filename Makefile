.PHONY:test

test:
	cd backend && mvn test

.PHONY:clean

clean:
	cd backend && mvn clean