CXX      = g++
CXXFLAGS = -std=c++17 -Wall -Wextra -Iinclude -MMD -MP
EXE      = $(if $(filter Windows_NT,$(OS)),.exe,)
TARGET   = build/game_store$(EXE)
SRC      = $(wildcard src/*.cpp)
OBJ      = $(SRC:src/%.cpp=build/%.o)

all: $(TARGET)

$(TARGET): $(OBJ)
	$(CXX) $(CXXFLAGS) -o $@ $(OBJ)

build/%.o: src/%.cpp
	@mkdir -p build
	$(CXX) $(CXXFLAGS) -c $< -o $@

run: $(TARGET)
	cd .. && ./cpp/$(TARGET)

clean:
	rm -rf build

-include $(OBJ:.o=.d)

.PHONY: all run clean
